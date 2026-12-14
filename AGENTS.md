# AGENTS.md

> 규칙의 출처: `(standard: Spring Boot)` = 프레임워크 표준을 채택, `(selected: user)` = 사용자 결정. 실제 적용 예는 `user/` · `board/` · `common/` 코드에 있다(각 docs 의 "근거").

## 용어

이 문서와 `docs/` 는 아래 용어로 통일한다 `(selected: user)`.

| 용어 | 뜻 | 이 프로젝트에서 |
|---|---|---|
| **앱** | 프로젝트 전체. 최상위 패키지 `com.relearn`, 메인 클래스 `RelearnApplication`, Gradle·`spring.application.name` 모두 `relearn` (Spring Initializr 규칙: 패키지 마지막 칸 = 앱 이름, 메인 클래스 = `<앱이름>Application`) | `relearn` |
| **모듈** | 기능 단위로 묶은 패키지 (NestJS 의 `UserModule` 과 같은 단위) | `user`(회원가입·로그인·토큰 재발급), `board`(게시판) |
| **계층** | 모듈 안에서 역할별로 나눈 것. 모듈에 하나뿐인 controller·service 는 모듈 바로 아래 파일로, 여러 개가 되는 것은 하위 패키지로 둔다 | 파일: `<Module>Controller` · `<Module>Service` / 하위 패키지: `interfaces` · `repositories` · `entities` · `dtos` (+ 필요 시 `security`) |
| **공통** | 어느 모듈에도 속하지 않는 것 | `common` — `config` · `exception` · `entities` · `validation` |
| **저장소 interface** | 서비스가 DB 에 접근할 때 의존하는 계약. 헥사고날의 "포트" | `UserRepositoryInterface` |
| **저장소 구현** | 저장소 interface 를 Spring Data JPA 로 구현한 클래스. 헥사고날의 "어댑터" | `UserRepository` |
| **엔티티** | DB 테이블과 1:1 인 JPA 클래스. 저장소 interface 를 통해 서비스까지 그대로 오간다 | `UserEntity`, `PostEntity` |

- "도메인" 이라는 말은 쓰지 않는다 — 이 프로젝트는 DDD(도메인 주도 설계)를 하지 않으므로, DDD 의 도메인 모델·애그리거트와 헷갈리지 않게 한다. 같은 이유로 **엔티티에 판단 메서드를 두지 않는다**(아래 "서비스 계층 규칙").
- 여기서 "모듈" 은 Java 모듈 시스템(`module-info.java`)이나 Gradle 멀티 모듈이 아니다. 하나의 Gradle 프로젝트 안의 패키지다.

## ⚠️ 주의사항

- 서버 기동(`./gradlew bootRun`)과 DB 컨테이너 기동·중지(`docker compose up -d` / `down`)는 **사용자가 직접** 실행한다. Claude 실행 금지.
- 테스트는 build 단계에서 **작성만** 하고 돌리지 않는다. 실행은 `/beaver:test`(또는 사용자의 `./gradlew test`). Testcontainers 를 쓰므로 Docker 가 켜져 있어야 한다.
- 문법·컴파일 확인은 `./gradlew compileJava compileTestJava` — Claude 가 실행해도 된다.
- 커밋은 사용자가 요청할 때만 한다.

## Architecture

Spring Boot 4.2 · Java 25 · Gradle(Groovy DSL) · Spring Web MVC · Spring Data JPA(Hibernate) + PostgreSQL(Docker) · Spring Security + OAuth2 Resource Server(JWT HS256) · Jakarta Bean Validation · springdoc-openapi 3 · Lombok · JUnit 5 + Testcontainers

**모듈 → 계층** 순서로 나눈다 `(selected: user)`. **모듈당 controller 1개, service 1개** — 하나뿐이라 폴더 없이 모듈 바로 아래 둔다(NestJS 의 `user.controller.ts` · `user.service.ts` 와 같은 자리). 여러 개가 되는 것만 하위 패키지로 둔다.

**DB 접근은 interface + 구현 세트로 한다** `(selected: user — 헥사고날의 포트·어댑터)` — 서비스는 `interfaces/` 의 저장소 interface 에만 의존하고, 구현 클래스와 Spring Data 는 `repositories/` 안에 둔다. 주고받는 값은 **엔티티 그대로**다 — 순수 객체(모델)로 따로 바꾸지 않는다 `(selected: user)`. 토큰 발급(JWT)·비밀번호 해시(BCrypt)는 이 대상이 아니다 — 서비스가 직접 쓴다.

```
src/main/java/com/relearn/
├── RelearnApplication.java        # 진입점
├── user/                          # 회원 모듈 — 가입 · 로그인 · 토큰 재발급
│   ├── UserController.java
│   ├── UserService.java           # interfaces 에만 의존
│   ├── interfaces/    UserRepositoryInterface, RefreshTokenRepositoryInterface
│   ├── repositories/  UserRepository, RefreshTokenRepository (구현)
│   │                  UserJpaRepository, RefreshTokenJpaRepository (Spring Data)
│   ├── entities/      UserEntity, RefreshTokenEntity
│   ├── security/      TokenProvider, TokenHash
│   └── dtos/          signup/, login/, tokenrefresh/  (기능 폴더마다 <기능>RequestDto · <기능>ResponseDto)
├── board/                         # 게시판 모듈 — 게시글 CRUD
│   ├── BoardController.java
│   ├── BoardService.java
│   ├── interfaces/    PostRepositoryInterface
│   ├── repositories/  PostRepository (구현), PostJpaRepository (Spring Data)
│   ├── entities/      PostEntity
│   └── dtos/          postlist/, postdetail/, postcreate/, postupdate/
└── common/                        # 공통 — config/, exception/, entities/(BaseTimeEntity, Uuid32), validation/
```

- 호출 방향: **controller → service → 저장소 interface ← 저장소 구현 → Spring Data(JPA)**. controller 는 저장소를 부르지 않고, service 는 `repositories/` 를 import 하지 않는다(`entities/` 는 쓴다).
- 한 모듈에 성격이 다른 진입점(예: 관리자용 API)이 생겨 controller·service 가 둘이 되면, 그때 나누는 방식을 사용자와 정한다.

→ 상세: [docs/architecture.md](docs/architecture.md)

## Conventions

- 패키지: controller·service 는 `com.relearn.<모듈>`, 그 밖은 `com.relearn.<모듈>.<계층>`, DTO 만 한 층 더 `com.relearn.<모듈>.dtos.<기능>`. 패키지 이름은 전부 소문자. 여러 개를 담는 계층 패키지는 **복수형** — `interfaces` · `repositories` · `entities` · `dtos` `(selected: user)`. 역할 이름인 `security` · `config` · `exception` · `validation` 은 그대로. (`interface` 는 Java 예약어라 패키지 이름으로 쓸 수 없다.)
- 클래스:
  - controller·service 는 **모듈 이름**(`UserController`, `BoardService`).
  - 저장소 interface `<대상>RepositoryInterface`, 그 구현 `<대상>Repository`, Spring Data 인터페이스 `<대상>JpaRepository` `(selected: user — NestJS 의 repository.interface.ts / repository.ts 짝)`.
  - 엔티티는 **`<대상>Entity`**(`UserEntity`, `PostEntity`).
- DTO 는 **기능 1개 = 폴더 1개, 클래스 1개 = 파일 1개** `(selected: user)`. `<모듈>/dtos/<기능 소문자>/` 안에 `<기능>RequestDto.java` · `<기능>ResponseDto.java` 를 둔다 — `user/dtos/signup/SignupRequestDto.java`, `SignupResponseDto.java`. 기능 이름은 `<대상><동작>`(`PostCreate`, `TokenRefresh`) 또는 한 단어(`Signup`, `Login`)이고, 폴더 이름은 그것을 소문자로 붙여 쓴다(`postcreate`, `tokenrefresh`). 클래스 이름은 폴더 안에서도 기능 이름을 다 붙인다 — `RequestDto` 로 줄이지 않는다(Swagger 스키마 이름이 클래스 이름이라 겹치면 덮어쓴다). 요청·응답이 없는 쪽은 만들지 않는다(목록·상세는 응답만 — 폴더에 파일 1개). 모양이 같아도 다른 기능의 DTO 를 재사용하지 않는다(`LoginResponseDto` 와 `TokenRefreshResponseDto` 는 따로). 응답 DTO 는 엔티티를 받는 `from(엔티티)` 를 가지고, service 안(트랜잭션 안)에서 부른다.
- DTO 는 record 가 아니라 **`public final class`** 로 쓴다 `(selected: user)` — `private final` 필드 · 모든 값을 받는 생성자 · `getX()` getter(한 줄)만. setter·`equals`/`hashCode`/`toString` 은 두지 않는다. getter 이름은 반드시 `getX()` — Jackson 은 일반 클래스에서 `getX()` 만 JSON 필드로 읽는다(`x()` 로 쓰면 응답이 `{}`). 요청 JSON 은 그 생성자로 만들어진다(Spring Boot Gradle 플러그인이 켜는 `-parameters` 덕에 매개변수 이름 = JSON 키). 검증·`@Schema` 어노테이션은 필드에 붙인다.
- DTO 를 쓰는 쪽은 기능 폴더에서 import 한다: `import com.relearn.user.dtos.signup.SignupRequestDto;`
- JSON 필드는 **camelCase**(Jackson 기본), DB 테이블·컬럼은 **snake_case**(Hibernate 기본 naming) `(standard: Spring Boot)`.
- 라우트는 **모듈 이름**을 따른다: `@RequestMapping("/api/v1/<모듈>")`(`/api/v1/user`, `/api/v1/board`, `/api/v1/board/{id}`). CRUD 가 아닌 동작은 모듈 아래 동사 경로(`/api/v1/user/login`) `(selected: user)`.
- 컨트롤러 입력은 타입 있는 DTO 만: `@Valid @RequestBody XRequestDto`, `@PathVariable String id`, `Pageable`. `Map`·`Object`·`HttpServletRequest` 파싱 금지.

→ 상세: [docs/conventions.md](docs/conventions.md)

## 서비스(비즈니스) 계층 규칙

- 비즈니스 규칙은 **전부 service** 에서 판단한다 — 중복 확인, 존재 확인, 본인 확인(`post.getAuthor().getId().equals(userId)`), 만료 확인(`token.getExpiresAt().isAfter(now)`), 유예 시각 계산. **엔티티에 판단 메서드(`isWrittenBy`, `isUsableAt` 같은)를 두지 않는다** `(selected: user — DDD 식 "행위를 가진 모델" 을 쓰지 않음)`. controller 는 DTO 를 넘기고 HTTP 상태·헤더만 정한다.
- service public 메서드 1개 = 유스케이스 1개(= API 1개).
- service 는 **저장소 interface** 를 주입받는다(`private final UserRepositoryInterface userRepository`). 구현 클래스·Spring Data 를 직접 쓰지 않는다.
- 트랜잭션: 클래스에 `@Transactional(readOnly = true)`, 쓰기 메서드에만 `@Transactional` `(standard: Spring Boot)`.
- 값 변경은 엔티티의 변경 메서드(`post.update(title, content)`, `token.changeExpiresAt(t)`)로 하고, 이어서 저장소 `save` 를 부른다 — 변경 감지로도 반영되지만, 저장 흐름이 코드에 드러나게 한다. public setter 금지.
- 다른 모듈의 데이터가 필요하면 그 모듈의 **저장소 interface** 를 주입해 읽는다(예: `BoardService` → `UserRepositoryInterface`). service 끼리 서로 주입해 순환을 만들지 않는다.

## 공통 로직 분리

- 상태 없는 순수 함수 → `final` 유틸 클래스(private 생성자 + `static` 메서드). 한 모듈에서만 쓰면 그 모듈 안(`user/security/TokenHash`), 모듈 무관이면 `common/`.
- 상태·생명주기·외부 연동(암호화 키, 토큰 발급) → `@Component` / `@Configuration` 빈.
- 설정값은 `@ConfigurationProperties("app.<영역>")` record 로 받고 생성자에서 값 검증(잘못되면 부팅 실패).

## Data Layer

- **저장소 interface**(`interfaces/<대상>RepositoryInterface`): 엔티티를 주고받는다. 메서드는 유스케이스가 쓰는 만큼만(`existsByLoginId`, `findByLoginId`, `save`, `delete` …) — `JpaRepository` 를 통째로 옮기지 않는다. 페이지 조회는 Spring Data Commons 의 `Page` · `Pageable` 을 쓴다.
- **저장소 구현**(`repositories/<대상>Repository`): `@Repository` 클래스, `implements <대상>RepositoryInterface`. 안에서 `<대상>JpaRepository` 로 읽고 쓴다. **모든 메서드를 try/catch(`DataAccessException`)로 감싸 DB 오류를 HTTP 오류로 바꾼다** `(selected: user)` — 제약 위반은 제약 이름별 분기(`uk_users_login_id` → 409), 나머지는 `RepositoryErrors.failed(e)`(500 통일 문구) + 로그. 쓰기는 `saveAndFlush`/`flush` 로 그 자리에서 반영해 DB 오류가 try 안에서 나게 한다. 쓰기 메서드에 `@Transactional`. 엔티티 속성 이름이 필요한 정렬 등은 여기서 정한다(`findAllLatestFirst`).
- **Spring Data**(`repositories/<대상>JpaRepository extends JpaRepository<<대상>Entity, String>`): 파생 쿼리 → 복잡하면 `@Query`(JPQL — 엔티티 이름은 클래스 이름). 응답에 연관 값(작성자 이름 등)이 필요하면 fetch join(`@EntityGraph`)으로 N+1 을 막는다. 저장소 구현 안에서만 쓴다(테스트의 행 수 확인은 예외).
- **엔티티**(`entities/`): `@Entity @Table(name = "<복수형 snake>")`, PK 는 **32자 문자열** `@Id @Uuid32 @Column(length = 32) String id` — UUID v4 에서 `-` 를 뺀 소문자 hex 를 INSERT 직전에 Hibernate 가 만든다(`common/entities/Uuid32`) `(selected: user)`. Lombok `@Getter` + `@NoArgsConstructor(access = PROTECTED)`, setter 없음. 담는 것은 **필드 · 생성 정적 팩토리(`create`/`issue`) · 값 변경 메서드(`update`/`changeExpiresAt`)뿐** — 판단 메서드 없음.
- 생성일·수정일은 `common/entities/BaseTimeEntity`(JPA Auditing `@CreatedDate`/`@LastModifiedDate`) 상속.
- 연관관계는 `@ManyToOne(fetch = LAZY)` + `@JoinColumn(name = "<대상>_id", nullable = false)` 단방향만. 모듈을 넘는 연관(`board` 의 `PostEntity` → `user` 의 `UserEntity`)도 같은 방식.
- 스키마는 `spring.jpa.hibernate.ddl-auto: update`(개발). 엔티티가 스키마의 기준이다. 유니크 제약은 `@Table(uniqueConstraints = …)` 로 엔티티에 선언.
- 목록은 `Pageable` 을 받아 `Page<T>` 를 반환하고, 직렬화는 `spring.data.web.pageable.serialization-mode: via-dto`.

→ 상세: [docs/data-layer.md](docs/data-layer.md)

## Validation

- `spring-boot-starter-validation`(Jakarta Bean Validation) — 요청 DTO 필드에 `@NotBlank` · `@NotNull` · `@Size` · `@Pattern` · `@Past` 등을 붙이고 컨트롤러 파라미터에 `@Valid` `(selected: user)`.
- 메시지는 어노테이션 `message` 속성에 **한국어로 직접** 쓴다(다국어 없음).
- 표준 어노테이션으로 안 되는 규칙만 커스텀 제약(`@Constraint` + `ConstraintValidator`)을 `common/validation/` 에 만든다.

```java
// board/dtos/postcreate/PostCreateRequestDto.java
/** 게시글 등록 요청 */
public final class PostCreateRequestDto {

    @Size(max = 100, message = "제목은 100자 이하여야 합니다.")
    @NotBlank(message = "제목을 입력해 주세요.")
    private final String title;

    @NotBlank(message = "본문을 입력해 주세요.")
    private final String content;

    /** 요청 JSON 도 이 생성자로 만들어진다 — Jackson 이 매개변수 이름과 JSON 키를 맞춘다 */
    public PostCreateRequestDto(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public String getTitle() { return title; }
    public String getContent() { return content; }
}

// board/dtos/postcreate/PostCreateResponseDto.java
/** 게시글 등록 결과 */
public final class PostCreateResponseDto {
    private final String id;
    private final String title;
    // … content, authorId, authorName, createdAt, updatedAt

    /** 모든 값을 받는 생성자 — 보통은 {@link #from(PostEntity)} 를 쓴다 */
    public PostCreateResponseDto(String id, String title, /* … */ LocalDateTime updatedAt) { /* this.x = x … */ }

    /** 게시글 엔티티 → 등록 결과 */
    public static PostCreateResponseDto from(PostEntity post) { /* … */ }

    public String getId() { return id; }
    public String getTitle() { return title; }
    // …
}
```

## Error & Response

- 에러 응답은 Spring 표준 **ProblemDetail**(RFC 9457, `application/problem+json`) 하나로 통일 `(standard: Spring Boot)`.
- 에러를 만드는 자리는 둘로 나뉜다 `(selected: user)`:
  - **DB 오류 → 저장소 구현**이 try/catch 로 만든다 — 제약 위반은 제약 이름별 409/400, 나머지는 500 통일 문구("요청을 처리하지 못했습니다.").
  - **비즈니스 규칙 위반 → service** 가 만든다 — 없음(404), 본인 아님(403), 로그인 실패(401), 중복(409, 먼저 조회로 확인). "없음" 의 뜻이 기능마다 다르므로(게시글 없음 = 404, 로그인 아이디 없음 = 401) 저장소는 `Optional` 만 돌려주고 판단하지 않는다.
- 둘 다 `throw new ResponseStatusException(HttpStatus.X, "<한국어 사유>")` — 사유가 응답 `detail` 이 된다.
- 검증 실패(400)는 `errors: [{field, message}]` 확장 필드를 붙인다. 401·403(Security 계층)도 같은 형식.
- 성공 상태: 생성 `201` + `Location`, 조회·수정 `200`, 삭제 `204`. controller 가 `ResponseEntity` 로 정한다. 조회 API 가 없는 생성(회원가입)은 가리킬 주소가 없으므로 `Location` 없이 `201` + 본문.
- 500 은 고정 문구만 내보내고 원인은 로그로만 남긴다.

→ 상세: [docs/error-handling.md](docs/error-handling.md)

## API & Docs

- springdoc-openapi — UI `/swagger-ui.html`, 문서 `/v3/api-docs`.
- 컨트롤러 클래스 `@Tag(name = "<모듈 한글 이름>")`(`"회원"`, `"게시판"`), 핸들러 `@Operation(summary = "<한 줄>")`, 인증이 필요한 핸들러는 `@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)`.
- 모든 public 클래스·메서드에 한 줄 Javadoc(한국어) — DTO 의 한 줄 getter 는 생략. 코드만 봐서는 모르는 제약(트랜잭션 의존, 불변식)만 길게 쓴다.

→ 상세: [docs/api.md](docs/api.md)

## Auth

- `common/config/SecurityConfig` 의 `SecurityFilterChain` 빈 하나에서 URL 별 권한을 선언한다: STATELESS, CSRF 끔, 공개 경로 `permitAll`, 나머지 `authenticated` `(selected: user)`.
- access 토큰은 `user/security/TokenProvider` 가 `JwtEncoder` 로 발급하고 Resource Server(`oauth2ResourceServer().jwt()`)가 서명·만료만 검증한다. 요청마다 DB 를 보지 않는다 `(selected: user)`.
- 공개 경로에서는 `BearerTokenResolver` 가 Authorization 헤더를 읽지 않는다(만료 토큰이 붙어도 재발급·목록이 막히지 않게).
- 로그인 회원 id 는 컨트롤러 파라미터 `@AuthenticationPrincipal Jwt jwt` → `jwt.getSubject()`(32자 회원 id). 요청 헤더를 직접 파싱하지 않는다.
- 동시 로그인은 기기마다 유지 — 로그인마다 refresh 토큰 행이 하나 생긴다 `(selected: user)`.

## Testing

- JUnit 5 + AssertJ + Testcontainers PostgreSQL(`@ServiceConnection`). **실제 DB 를 쓰고 저장소를 mock 하지 않는다** — 저장소 구현의 쿼리 매핑까지 같이 검증된다 `(standard: Spring Boot)`.
- 테스트 준비·확인은 **저장소 interface** 로 한다(`userRepository.save(UserEntity.create(...))`, `postRepository.findById(id)`). 행 수처럼 interface 에 없는 확인만 `<대상>JpaRepository` 를 쓴다(`count()`).
- 위치는 테스트 대상과 같은 패키지: service 테스트 `src/test/java/com/relearn/<모듈>/<Module>ServiceTest`, HTTP 계층(보안·검증 응답 형식) 테스트 `<모듈>/<Module>ControllerTest`(`@AutoConfigureMockMvc` + `MockMvcTester`). 공통 지원 클래스는 `com.relearn.support`.
- 테스트는 spec 결과표의 ✓ 행만 만든다.
- 실행 `./gradlew test`, 단일 `./gradlew test --tests "*<이름>*"`.

→ 상세: [docs/testing.md](docs/testing.md)

## Checklist

- [ ] 새 기능은 맞는 모듈(`user` · `board` 또는 새 모듈)에 둔다 — API 는 모듈의 `<Module>Controller` · `<Module>Service`(모듈당 1개, 모듈 바로 아래)에 메서드로 추가
- [ ] DB 접근은 `interfaces/<대상>RepositoryInterface` + `repositories/<대상>Repository`(구현) + `repositories/<대상>JpaRepository` 세트. service 는 interface 만 주입, `repositories/` import 없음
- [ ] 판단(본인·만료·중복·존재 확인)은 service 에서 엔티티 getter 로 — 엔티티에 판단 메서드 없음
- [ ] 값 변경은 엔티티 변경 메서드 → 저장소 `save`
- [ ] controller 에 비즈니스 로직 없음, 저장소 직접 호출 없음
- [ ] 컨트롤러 입력은 `@Valid` 요청 DTO · `@PathVariable` · `Pageable` 만
- [ ] DTO 는 기능마다 `dtos/<기능 소문자>/` 폴더, 그 안에 `<기능>RequestDto.java` · `<기능>ResponseDto.java`(`final class` 1개 = 파일 1개 — `private final` 필드 · 생성자 · `getX()`), 응답은 `from(엔티티)` — 엔티티를 응답으로 직접 내보내지 않음
- [ ] 검증 어노테이션마다 한국어 `message`
- [ ] 엔티티: `@Table(name = 복수 snake)`, PK `@Id @Uuid32 @Column(length = 32) String id`, `@NoArgsConstructor(access = PROTECTED)`, setter 없음, `BaseTimeEntity` 상속
- [ ] `@ManyToOne(fetch = LAZY)` 단방향, 목록·상세에서 연관 값을 쓰면 `@EntityGraph`
- [ ] service 클래스 `@Transactional(readOnly = true)`, 쓰기 메서드 `@Transactional`. 저장소 구현의 쓰기 메서드도 `@Transactional`
- [ ] 저장소 구현의 모든 메서드는 try/catch(`DataAccessException`) — 제약 위반은 이름별 분기, 나머지는 `RepositoryErrors.failed(e)` + 로그. 쓰기는 `saveAndFlush`/`flush`
- [ ] 비즈니스 실패(없음·본인 아님·로그인 실패·중복)는 service 가 `ResponseStatusException(상태, 한국어 사유)` → ProblemDetail
- [ ] 생성 201+Location(조회 API 가 없으면 Location 생략) / 조회·수정 200 / 삭제 204
- [ ] 보호 핸들러는 SecurityConfig 경로 규칙 + `@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)`, 회원 id 는 `@AuthenticationPrincipal Jwt`
- [ ] Swagger `@Tag` / `@Operation(summary)` 완비, public 메서드 한 줄 Javadoc
- [ ] 테스트는 Testcontainers 실 DB, spec ✓ 행만, build 단계에서는 작성만
- [ ] 문서에서는 "도메인" 대신 "모듈" · "계층" · "공통" 용어를 쓴다
