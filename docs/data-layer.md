# Data Layer

Spring Data JPA(Hibernate) + PostgreSQL. DB 접근은 **interface + 구현 세트**(헥사고날의 포트·어댑터)로 하고, 주고받는 값은 엔티티 그대로다. 근거: [PostRepositoryInterface](../src/main/java/com/relearn/board/interfaces/PostRepositoryInterface.java) · [PostRepository](../src/main/java/com/relearn/board/repositories/PostRepository.java) · [PostJpaRepository](../src/main/java/com/relearn/board/repositories/PostJpaRepository.java) · [PostEntity](../src/main/java/com/relearn/board/entities/PostEntity.java) · [BaseTimeEntity](../src/main/java/com/relearn/common/entities/BaseTimeEntity.java)

## 한 대상에 파일 4개

DB 에 저장하는 대상(회원, 게시글, refresh 토큰) 하나마다 아래 네 개가 한 세트다.

| 파일 | 위치 | 역할 | 서비스가 아는가 |
|---|---|---|---|
| `<대상>RepositoryInterface` | `interfaces/` | 서비스가 의존하는 계약 (헥사고날 "포트") | ✅ |
| `<대상>Entity` | `entities/` | DB 테이블과 1:1 인 JPA 클래스 — 계약을 통해 오가는 값 | ✅ |
| `<대상>Repository` | `repositories/` | interface 구현 (헥사고날 "어댑터") | ❌ |
| `<대상>JpaRepository` | `repositories/` | Spring Data 인터페이스 — 실제 쿼리 | ❌ |

```
BoardService ──▶ PostRepositoryInterface ◀── PostRepository ──▶ PostJpaRepository ──▶ DB
                     (PostEntity 를 주고받음)
```

- 서비스는 `repositories/` 를 import 하지 않는다 — 저장 방식(쿼리, 다른 저장소)을 바꿀 때 구현만 갈아끼운다.
- 순수 객체(모델)로 따로 바꾸지 않는다 `(selected: user)` — 파일·변환 코드가 줄어드는 대신 서비스가 JPA 엔티티를 본다.

## Repository Interface Rules (`interfaces/`)

- 이름 `<대상>RepositoryInterface`. 엔티티를 주고받는다.
- 메서드는 유스케이스가 실제로 쓰는 것만 — `JpaRepository` 의 메서드를 통째로 옮기지 않는다.
- 단건 조회는 `Optional<엔티티>` → service 에서 `orElseThrow(() -> new ResponseStatusException(...))`.
- `save(엔티티)` 는 저장된 엔티티(id·작성일 채워짐)를 돌려준다.
- 페이지 조회는 Spring Data Commons 의 `Page` · `Pageable` 을 쓴다. 정렬처럼 엔티티 속성 이름이 필요한 것은 메서드 이름으로 드러내고 구현이 정한다(`findAllLatestFirst`).

```java
public interface PostRepositoryInterface {
    Page<PostEntity> findAllLatestFirst(Pageable pageable);
    Optional<PostEntity> findById(String id);
    PostEntity save(PostEntity post);
    void delete(PostEntity post);
}
```

## Repository Implementation Rules (`repositories/<대상>Repository`)

- `@Repository` 클래스, `implements <대상>RepositoryInterface`, 생성자 주입(`@RequiredArgsConstructor`). 안에서 `<대상>JpaRepository` 에 위임한다.
- 쓰기 메서드에 `@Transactional` — 서비스 트랜잭션이 있으면 거기 합류하고, 없으면(테스트 준비 등) 스스로 연다.
- **모든 메서드를 try/catch(`DataAccessException`)로 감싼다** — DB 오류를 HTTP 오류로 바꾸는 곳이 저장소 구현이다(→ [error-handling.md](error-handling.md)).
  - 제약 위반은 제약 이름별로 분기한다: `RepositoryErrors.isViolationOf(e, "uk_users_login_id")` → 409 "이미 사용 중인 아이디입니다.".
  - 나머지는 로그를 남기고 `throw RepositoryErrors.failed(e)` — 500 통일 문구("요청을 처리하지 못했습니다.").
- 쓰기는 `saveAndFlush` · `flush` 로 그 자리에서 DB 에 반영한다 — 반영을 트랜잭션 끝으로 미루면 DB 오류가 try 밖(커밋 시점)에서 나서 잡을 수 없다. 덤으로 `@LastModifiedDate` 수정일이 바로 채워진다.
- "없음" 은 `Optional` 로만 돌려주고 404 등으로 판단하지 않는다 — 뜻이 기능마다 달라서 service 가 정한다(게시글 없음 = 404, 로그인 아이디 없음 = 401).

```java
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRepository implements UserRepositoryInterface {

    private static final String UK_LOGIN_ID = "uk_users_login_id";

    private final UserJpaRepository userJpaRepository;

    @Override
    public Optional<UserEntity> findByLoginId(String loginId) {
        try {
            return userJpaRepository.findByLoginId(loginId);
        } catch (DataAccessException e) {
            log.error("아이디로 회원 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    @Override
    @Transactional
    public UserEntity save(UserEntity user) {
        try {
            return userJpaRepository.saveAndFlush(user);
        } catch (DataAccessException e) {
            if (RepositoryErrors.isViolationOf(e, UK_LOGIN_ID)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
            }
            log.error("회원 저장 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }
    // …
}
```

## Spring Data Rules (`repositories/<대상>JpaRepository`)

- `public interface <대상>JpaRepository extends JpaRepository<<대상>Entity, String>` — 저장소 구현 안에서만 쓴다(테스트의 행 수 확인 `count()` 는 예외).
- 조회 방법 우선순위: 파생 쿼리(`findByLoginId`) → `@EntityGraph` → `@Query`(JPQL — 엔티티 이름이 클래스 이름이다: `select p from PostEntity p`). 네이티브 SQL 은 JPQL 로 안 될 때만.
- 응답에 연관 값(작성자 이름 등)이 필요하면 `@EntityGraph` 로 한 번에 읽는다(N+1 방지).

```java
public interface PostJpaRepository extends JpaRepository<PostEntity, String> {

    @EntityGraph(attributePaths = "author")
    Page<PostEntity> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = "author")
    Optional<PostEntity> findWithAuthorById(String id);
}
```

## Entity Rules (`entities/`)

- 클래스 이름 `<대상>Entity`(`PostEntity`), 테이블 이름은 `@Table(name = "<복수 snake>")` 로 따로 정한다(`posts`).
- 컬럼명은 Hibernate 기본 naming(camelCase 필드 → snake_case 컬럼)에 맡기고 `@Column(name)` 은 쓰지 않는다.
- PK: `@Id @Uuid32 @Column(length = 32) private String id;` `(selected: user)` — UUID v4 에서 `-` 를 뺀 32자 소문자 hex(`varchar(32)`).
  - `common/entities/Uuid32` 어노테이션 + `Uuid32Generator`(Hibernate `BeforeExecutionGenerator`)가 INSERT 직전에 값을 넣는다. 엔티티 팩토리(`create`)는 id 를 정하지 않는다 — id 가 비어 있어야 Spring Data `save` 가 새 행으로 보고 `persist` 한다(직접 넣으면 `merge` 로 SELECT 가 한 번 더 나간다).
  - FK 컬럼(`user_id`)도 PK 를 따라 `varchar(32)` 가 된다.
  - id 는 무작위라 작성 순서를 담지 않는다 — 순서가 필요하면 `createdAt` 으로 정렬한다(목록은 `createdAt desc, id desc`, id 는 같은 시각일 때 순서를 고정하는 용도).
- 필수 컬럼은 `@Column(nullable = false)`, 길이는 `length`, 긴 본문은 `columnDefinition = "text"`.
- Lombok: `@Getter` + `@NoArgsConstructor(access = AccessLevel.PROTECTED)`. `@Setter` · `@Data` 금지.
- 담는 것은 **필드 · 생성 정적 팩토리(`create`, `issue`) · 값 변경 메서드(`update`, `changeExpiresAt`)** 뿐이다. "본인 글인가", "만료됐나" 같은 **판단 메서드는 두지 않는다** — 판단은 service 가 getter 로 한다(DDD 식 "행위를 가진 모델" 을 쓰지 않음).
- 생성일·수정일: `common/entities/BaseTimeEntity` 상속(`@MappedSuperclass` + `@EntityListeners(AuditingEntityListener.class)`, `JpaConfig` 의 `@EnableJpaAuditing`).
- 연관관계: `@ManyToOne(fetch = FetchType.LAZY)` + `@JoinColumn(name = "<대상>_id", nullable = false)`. 단방향만. LAZY 연관의 `getId()` 는 그 행을 읽지 않는다.
- 스키마는 `ddl-auto: update` 로 엔티티에서 만든다. 마이그레이션 도구 없음. `update` 는 컬럼 추가만 하고 타입 변경(예: PK `bigint` → `varchar(32)`)은 하지 않는다 — 그런 변경 뒤에는 로컬 DB 를 비우고 다시 만든다.

```java
@Entity
@Table(name = "posts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostEntity extends BaseTimeEntity {

    @Id
    @Uuid32
    @Column(length = 32)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity author;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    /** 새 게시글 */
    public static PostEntity create(UserEntity author, String title, String content) { /* … */ }

    /** 제목·본문 전체 교체 */
    public void update(String title, String content) { /* … */ }
}
```

### Constraint Naming Standard

PK·FK 이름은 Hibernate 자동 이름에 맡긴다. 직접 선언하는 것은 유니크 제약뿐이다.

| 종류 | 패턴 | 예 |
|---|---|---|
| UK | `uk_<테이블>_<컬럼>` | `uk_users_login_id` |

## 값 변경 흐름

service 가 판단하고, 엔티티 변경 메서드로 값을 바꾼 뒤, 저장소 `save` 를 부른다.

```java
PostEntity post = postRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."));
if (!post.getAuthor().getId().equals(userId)) {                       // 판단은 service
    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 쓴 글만 수정할 수 있습니다.");
}
post.update(request.getTitle(), request.getContent());                       // 값 변경은 엔티티 메서드
PostEntity updated = postRepository.save(post);                         // 저장(수정일 즉시 반영)
```

## Pagination / List Query Pattern

1. controller 가 `@PageableDefault(size = 10) Pageable pageable` 로 받는다(`page` 0부터, `size`).
2. service 가 저장소 interface 의 목록 메서드(`findAllLatestFirst(pageable)`)를 부른다.
3. 저장소 구현이 정렬을 고정해 `PageRequest.of(page, size, Sort…)` 로 다시 만들고(클라이언트 `sort` 무시) `Page<XEntity>` 를 돌려준다.
4. service 가 `page.map(XListResponseDto::from)` 으로 바꿔 controller 에 넘긴다. `spring.data.web.pageable.serialization-mode: via-dto` 가 `{ content, page: { size, number, totalElements, totalPages } }` 로 직렬화한다.
5. `size` 상한은 `spring.data.web.pageable.max-page-size` 로 둔다.

## Transaction

- 유스케이스 경계는 service — 클래스 `@Transactional(readOnly = true)`, 쓰기 메서드 `@Transactional`. 저장소 구현의 쓰기 메서드도 `@Transactional`(합류).
- `open-in-view: false` — LAZY 연관(작성자 이름 등)을 응답에 쓰려면 service 트랜잭션 안에서 DTO 로 바꿔 반환한다.
