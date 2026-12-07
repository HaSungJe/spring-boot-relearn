# 04. PostgreSQL(Docker) + JPA 연결

## Docker로 PostgreSQL 띄우기

`compose.yaml`:

```yaml
services:
  postgres:
    image: postgres:19-alpine          # PostgreSQL 19, 가벼운 alpine 이미지
    container_name: board-postgres
    environment:                       # 처음 실행할 때 이 값으로 DB와 사용자를 만든다
      POSTGRES_DB: board
      POSTGRES_USER: board
      POSTGRES_PASSWORD: board
    ports:
      - "5432:5432"                    # 내 PC 5432 → 컨테이너 5432
    volumes:
      - board-postgres-data:/var/lib/postgresql   # 데이터를 named volume 에 보관
volumes:
  board-postgres-data:
```

**PostgreSQL 18 이상 이미지는 데이터 경로가 바뀌었다.** 예전 예제에 나오는 `/var/lib/postgresql/data`가 아니라 `/var/lib/postgresql`에 볼륨을 연결해야 한다.

| 명령 | 하는 일 |
|---|---|
| `docker compose up -d` | 백그라운드로 시작(없으면 이미지를 내려받는다) |
| `docker compose ps` | 상태 확인 |
| `docker compose logs -f postgres` | 로그 보기 |
| `docker compose down` | 중지·삭제(데이터는 volume에 남는다) |
| `docker compose down -v` | 데이터까지 삭제(DB 초기화) |

내 PC에 이미 PostgreSQL이 설치되어 5432를 쓰고 있다면, 포트를 `"5433:5432"`로 바꾸고 `application.yml`의 url도 `5433`으로 바꾼다.

## 앱 쪽 연결 설정

`application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/board
    username: board
    password: board
  jpa:
    hibernate:
      ddl-auto: update
    open-in-view: false
    properties:
      hibernate:
        format_sql: true
logging:
  level:
    org.hibernate.SQL: debug
```

- **datasource:** 이 값과 `postgresql` 드라이버가 있으면 Boot가 커넥션 풀(HikariCP)을 만든다. 시작 로그의 `HikariPool-1 - Start completed`가 연결 성공 표시다.
- **`ddl-auto: update`:** 엔티티 클래스를 보고 테이블이 없으면 만들고, 컬럼이 추가되면 `ALTER`한다. 컬럼을 지우거나 이름을 바꾼 것은 반영하지 않는다. **개발용**이다. 운영에서는 Flyway 같은 마이그레이션 도구로 스키마를 관리하고 `validate` 또는 `none`을 쓴다.
  - 시작할 때 `constraint "uk..." of relation "members" does not exist, skipping` 경고가 보일 수 있다. Hibernate가 unique 제약을 다시 만들기 전에 "있으면 지우기"를 시도하면서 나오는 메시지다. 무시해도 된다.
- **`open-in-view: false`:** 기본값(true)이면 HTTP 요청이 끝날 때까지 DB 연결을 붙잡고 있다. API 서버에서는 필요 없으므로 꺼서 트랜잭션이 끝나면 바로 연결을 반환하게 한다.
- **`org.hibernate.SQL: debug`:** 실행되는 SQL을 로그로 본다. 학습용이다.

## JPA 엔티티

```java
@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberJpaEntity extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 100)
	private String email;
	...
}
```

| 요소 | 의미 |
|---|---|
| `@Entity` | 이 클래스는 테이블과 매핑된다 |
| `@Table(name = "members")` | 테이블 이름. 생략하면 클래스 이름을 쓴다 |
| `@Id` + `@GeneratedValue(IDENTITY)` | PK. 값은 DB가 자동 증가로 만든다 |
| `@Column(nullable, unique, length)` | 컬럼 제약. `ddl-auto`로 테이블을 만들 때 반영된다 |
| `@NoArgsConstructor(PROTECTED)` | JPA는 기본 생성자로 객체를 만든 뒤 값을 채운다. 외부에서 빈 객체를 만들지 못하게 `protected`로 둔다 |
| setter 없음 | 값 변경은 의미 있는 메서드로만 하게 한다 |

### 생성일·수정일 자동 기록 (JPA Auditing)

```java
@MappedSuperclass                                   // 테이블이 되지 않고 컬럼만 물려준다
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseTimeEntity {
	@CreatedDate      private LocalDateTime createdAt;
	@LastModifiedDate private LocalDateTime updatedAt;
}
```

`JpaConfig`의 `@EnableJpaAuditing`이 켜져 있어야 동작한다.

## Spring Data JPA 리포지토리

```java
public interface MemberJpaRepository extends JpaRepository<MemberJpaEntity, Long> {
	Optional<MemberJpaEntity> findByEmail(String email);
	boolean existsByEmail(String email);
}
```

- 인터페이스만 만들면 구현체는 Spring이 런타임에 만든다.
- `JpaRepository`를 상속하면 `save`, `findById`, `findAll`, `delete`, `count` 등을 바로 쓸 수 있다.
- **메서드 이름으로 쿼리를 만든다.** `findByEmail`은 `select ... where email = ?`, `existsByEmail`은 `select ... limit 1`이 된다.

## 어댑터: 포트 구현 + 변환

`MemberPersistenceAdapter`는 `LoadMemberPort`와 `SaveMemberPort`를 구현한다.

```java
@Override
public Member save(Member member) {
	try {
		return memberJpaRepository.saveAndFlush(MemberJpaEntity.from(member)).toDomain();
	}
	catch (DataIntegrityViolationException e) {
		if (isUniqueViolation(e)) {               // SQLState 23505
			throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
		}
		throw e;
	}
}
```

- **`saveAndFlush`:** `save`는 INSERT를 트랜잭션 커밋 직전까지 미룰 수 있다. `saveAndFlush`는 바로 실행해서 unique 위반을 이 자리에서 잡는다.
- **왜 DB 예외를 잡나:** 서비스가 `existsByEmail`로 미리 검사하지만, 같은 이메일로 **동시에** 두 요청이 오면 둘 다 검사를 통과할 수 있다. 최종 방어선은 DB의 unique 제약이다. 그 예외를 도메인 예외로 바꿔서, 이 경우에도 500이 아니라 409가 나가게 한다.

## 영속성 컨텍스트와 변경 감지 (미리보기)

JPA는 트랜잭션 안에서 조회한 엔티티를 **영속성 컨텍스트**(1차 캐시)에 보관한다. 트랜잭션이 끝날 때 처음 상태와 비교해서, 바뀐 필드가 있으면 **`save`를 호출하지 않아도 UPDATE를 실행**한다(변경 감지, dirty checking). 다음 단계인 게시글 수정에서 이 방식을 쓴다.

## DB에서 직접 확인하기

```powershell
docker exec -it board-postgres psql -U board -c "\d members"
```

```powershell
docker exec -it board-postgres psql -U board -c "select id, email, nickname, created_at from members"
```

비밀번호 컬럼에는 `$2a$10$...`로 시작하는 BCrypt 해시가 저장된다.
