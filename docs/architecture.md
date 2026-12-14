# Architecture

Spring Boot 4.2 · Java 25 · Gradle(Groovy DSL) · Spring Web MVC · Spring Data JPA + PostgreSQL · Spring Security + OAuth2 Resource Server(JWT) · Bean Validation · springdoc-openapi 3 · Lombok · JUnit 5 + Testcontainers
근거: [build.gradle](../build.gradle) · [application.yml](../src/main/resources/application.yml)

## 용어

| 용어 | 뜻 | 예 |
|---|---|---|
| 모듈 | 기능 단위로 묶은 패키지. NestJS 의 `UserModule` 과 같은 단위 | `user`, `board` |
| 계층 | 모듈 안에서 역할별로 나눈 것. 모듈에 하나뿐인 controller·service 는 모듈 바로 아래 파일, 여러 개가 되는 것은 하위 패키지 | `UserController`·`UserService` / `interfaces`, `repositories`, `entities`, `dtos` |
| 공통 | 어느 모듈에도 속하지 않는 것 | `common` |
| 저장소 interface | 서비스가 DB 에 접근할 때 의존하는 계약 (헥사고날 "포트") | `UserRepositoryInterface` |
| 저장소 구현 | 저장소 interface 의 Spring Data JPA 구현 (헥사고날 "어댑터") | `UserRepository` |
| 엔티티 | DB 테이블과 1:1 인 JPA 클래스 — 저장소 interface 를 통해 서비스까지 오간다 | `UserEntity`, `PostEntity` |

- "도메인" 은 쓰지 않는다 — DDD 의 도메인 모델과 헷갈리지 않게. 같은 이유로 엔티티에 판단 메서드를 두지 않는다(판단은 service).
- "모듈" 은 Java 모듈 시스템(`module-info.java`)이나 Gradle 멀티 모듈이 아니라, 한 Gradle 프로젝트 안의 패키지다.

## Directory Layout

**모듈 → 계층** 순서로 나눈다. 모듈당 controller·service 는 1개씩이라 폴더 없이 모듈 바로 아래 두고, 여러 개가 되는 것만 하위 패키지(복수형 이름)로 둔다.

```
/
├── build.gradle · settings.gradle · gradlew(.bat) · gradle/wrapper/
├── compose.yaml                       # 로컬 PostgreSQL (사용자가 직접 up/down)
├── src/main/java/com/relearn/
│   ├── RelearnApplication.java        # @SpringBootApplication 진입점 (com.relearn 아래를 전부 스캔)
│   ├── user/                          # 회원 모듈 — 가입 · 로그인 · 토큰 재발급
│   │   ├── UserController.java        (/api/v1/user/**)
│   │   ├── UserService.java
│   │   ├── interfaces/    UserRepositoryInterface, RefreshTokenRepositoryInterface
│   │   ├── repositories/  UserRepository, RefreshTokenRepository (구현)
│   │   │                  UserJpaRepository, RefreshTokenJpaRepository (Spring Data)
│   │   ├── entities/      UserEntity, RefreshTokenEntity
│   │   ├── security/      TokenProvider(access JWT · refresh 문자열 발급), TokenHash(SHA-256)
│   │   └── dtos/          signup/, login/, tokenrefresh/ (기능 폴더마다 <기능>RequestDto · <기능>ResponseDto)
│   ├── board/                         # 게시판 모듈 — 게시글 CRUD
│   │   ├── BoardController.java       (/api/v1/board/**)
│   │   ├── BoardService.java
│   │   ├── interfaces/    PostRepositoryInterface
│   │   ├── repositories/  PostRepository (구현), PostJpaRepository (Spring Data)
│   │   ├── entities/      PostEntity
│   │   └── dtos/          postlist/, postdetail/, postcreate/, postupdate/
│   └── common/                        # 공통
│       ├── config/      SecurityConfig, JwtProperties, JpaConfig, OpenApiConfig
│       ├── exception/   GlobalExceptionHandler (ProblemDetail), RepositoryErrors (DB 오류 변환)
│       ├── entities/    BaseTimeEntity, Uuid32 (+ Generator — 32자 UUID PK)
│       └── validation/  MaxUtf8Bytes (+ Validator)
├── src/main/resources/application.yml
└── src/test/java/com/relearn/         # 테스트 대상과 같은 패키지 (user/UserServiceTest …) + support/(테스트 공통)
```

## Layer Boundaries

**DB 접근은 interface + 구현 세트**(헥사고날의 포트·어댑터) — 서비스는 저장소 interface 에만 의존하고, 구현과 Spring Data 는 `repositories/` 안에 있다. 주고받는 값은 엔티티 그대로다(순수 객체로 바꾸지 않음). 토큰 발급(JWT)·비밀번호 해시(BCrypt)는 이 대상이 아니다(서비스가 직접 씀).

```
Controller ──▶ Service ──▶ <대상>RepositoryInterface ◀── <대상>Repository ──▶ <대상>JpaRepository ──▶ DB
   dtos        entities          (interfaces)              (repositories)
```

| 계층 | 할 일 | 하지 말 것 |
|---|---|---|
| controller (`@RestController`) | 라우팅, `@Valid` 입력 수신, 로그인 회원 id 추출, `ResponseEntity` 상태·헤더, Swagger 어노테이션 | 비즈니스 분기, 저장소 호출, 트랜잭션 |
| service (`@Service`) | 비즈니스 판단(없음·본인·만료·중복), 트랜잭션 경계, 엔티티 ↔ DTO 변환, 비즈니스 `ResponseStatusException` throw | `repositories/` import, HTTP 객체(`HttpServletRequest`) 의존 |
| 저장소 interface (`interfaces/`) | 서비스가 쓰는 조회·저장 계약 | 판단 |
| 저장소 구현 (`repositories/`) | interface 구현, Spring Data 로 읽고 쓰기, **DB 오류 try/catch → HTTP 오류** | 비즈니스 판단(없음 → 404 등) |
| 엔티티 (`entities/`) | 테이블 매핑, 생성 팩토리, 값 변경 메서드 | 판단 메서드, API 응답으로 직접 노출 |
| dto (`dtos/`) | 요청 검증 어노테이션, 응답 모양 (`from(엔티티)`) | 로직 |

- 모듈 사이: 다른 모듈의 데이터는 그 모듈의 **저장소 interface** 를 service 에 주입해 읽는다(`BoardService` → `UserRepositoryInterface`). 엔티티 연관은 모듈을 넘을 수 있다(`PostEntity.author` → `UserEntity`). service 끼리는 주입하지 않는다.

## Minimal File Structure for a New Module

```
<모듈>/
├── <Module>Controller.java            # 모듈당 1개
├── <Module>Service.java               # 모듈당 1개
├── interfaces/<대상>RepositoryInterface.java
├── repositories/<대상>Repository.java       # implements 위 interface, 메서드마다 try/catch
├── repositories/<대상>JpaRepository.java    # extends JpaRepository<<대상>Entity, String>
├── entities/<대상>Entity.java
└── dtos/<기능 소문자>/                 # <기능>RequestDto.java · <기능>ResponseDto.java (final class 1개 = 파일 1개)
```

## Procedure for Adding a Feature

1. 기존 모듈(`user`, `board`)에 속하면 그 모듈의 `<Module>Controller` · `<Module>Service` 에 메서드를 추가한다. 어디에도 속하지 않는 새 기능 묶음이면 `com.relearn.<새 모듈>` 을 만들고 위 구조를 따른다(컴포넌트 스캔이 자동 등록 — 별도 모듈 등록 없음).
2. 새 저장 대상이면 네 개 세트를 만든다: 엔티티 → Spring Data → 저장소 interface → 저장소 구현(→ [data-layer.md](data-layer.md)). 기존 대상에 조회가 늘면 interface 와 구현에 메서드를 함께 추가한다(구현은 try/catch 로).
3. 엔티티는 `common.entities.BaseTimeEntity` 상속, `@Table(name = 복수 snake)`, PK 는 `@Id @Uuid32 @Column(length = 32) String id`.
4. 공개 경로가 있으면 `common/config/SecurityConfig` 의 `PUBLIC_ENDPOINTS` 에 추가한다(없으면 기본이 인증 필요).
5. 새 테이블이면 테스트 공통 부모(`support/IntegrationTestSupport`)의 `TRUNCATE` 목록에 추가한다.
6. spec ✓ 행에 맞춰 `src/test/java/com/relearn/<모듈>/` 의 `<Module>ServiceTest` · `<Module>ControllerTest` 에 테스트를 작성한다.

## Key Patterns

### DI / Dependency Injection
생성자 주입만 쓴다. Lombok `@RequiredArgsConstructor` + `private final` 필드. 필드 `@Autowired` 금지(테스트 클래스 제외). 서비스의 저장소 필드는 **interface 타입**이다 — Spring 이 구현(`@Repository` 클래스)을 찾아 넣는다(구현이 하나라 따로 지정할 필요 없음).

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {
    private final PostRepositoryInterface postRepository;
    private final UserRepositoryInterface userRepository;
}
```

### Transaction
service 클래스 레벨 `@Transactional(readOnly = true)`, 데이터를 바꾸는 메서드에 `@Transactional`. 저장소 구현의 쓰기 메서드도 `@Transactional`(서비스 트랜잭션에 합류). `spring.jpa.open-in-view: false` — LAZY 연관(작성자 이름 등)을 응답에 쓰려면 service 트랜잭션 안에서 DTO 로 바꿔 반환한다.

### Boundary / Environment
- 설정 파일은 `application.yml` 하나(프로필 분리 없음). 비밀값은 `${ENV:개발기본값}` 형태로 환경변수가 덮어쓴다(`JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- 앱 고유 설정은 `app.*` 네임스페이스 + `@ConfigurationProperties` record(`common/config/JwtProperties`).
