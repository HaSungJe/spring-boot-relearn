# Report — 회원 인증

## Feature Summary
- **Feature**: 회원 인증 — 가입·로그인·토큰 재발급
- **Entry point**: `POST /api/v1/auth/signup` · `POST /api/v1/auth/login` · `POST /api/v1/auth/refresh`
- **Domain**: auth (+ user, 프로젝트 뼈대 common)

## Created/Modified/Deleted Files
| File | Change Type | Description |
|------|-----------|------|
| `gradlew` · `gradlew.bat` · `gradle/wrapper/*` | created | 직전 커밋의 Gradle Wrapper 9.9.3 그대로 |
| `settings.gradle` · `build.gradle` | created | Spring Boot 4.2.0, Java 25 toolchain, 의존성 |
| `compose.yaml` | created | 로컬 PostgreSQL 18 |
| `.env.example` | created | 덮어쓸 환경변수 목록 |
| `src/main/resources/application.yml` | created | DB·JPA·ProblemDetail·페이지·JWT 설정 |
| `src/main/java/com/example/board/BoardApplication.java` | created | 진입점 |
| `.../common/config/JwtProperties.java` | created | `app.jwt.*` — 키 길이·필수값 부팅 검증 |
| `.../common/config/SecurityConfig.java` | created | 필터 체인, 공개 경로 토큰 무시, JWT 인코더·디코더, BCrypt |
| `.../common/config/JpaConfig.java` · `OpenApiConfig.java` | created | Auditing, `bearerAuth` 스킴 |
| `.../common/exception/GlobalExceptionHandler.java` | created | ProblemDetail 통일 (`errors`, 409, 401, 403, 500) |
| `.../common/entity/BaseTimeEntity.java` | created | 생성·수정일 |
| `.../common/validation/MaxUtf8Bytes.java` · `MaxUtf8BytesValidator.java` | created | UTF-8 바이트 상한 제약 |
| `.../user/User.java` · `UserRepository.java` | created | 회원 엔티티·저장소 |
| `.../auth/AuthService.java` | created | 가입·로그인·재발급 |
| `.../auth/RefreshToken.java` · `RefreshTokenRepository.java` | created | refresh 행 + 유예 규칙 |
| `.../auth/TokenProvider.java` · `TokenHash.java` | created | access JWT · refresh 문자열 · SHA-256 |
| `.../auth/AuthController.java` · `auth/dto/*` (5) | created | 진입점 3개, 요청·응답 record |
| `src/test/java/com/example/board/support/*` (2) | created | Testcontainers 설정, 공통 부모 |
| `src/test/java/com/example/board/auth/AuthServiceTest.java` · `AuthApiTest.java` | created | 테스트 15건 |

## Tests Written
spec ✓ 행 15건 그대로.
- `AuthServiceTest` (12): 가입 정상(해시 저장 확인)·중복 409, 로그인 정상(access `sub` 검증·refresh 행)·두 기기·틀린 비밀번호·없는 아이디·72바이트 초과, 재발급 정상(이전 행 1분 이내)·유예 내 재사용·유예 안 늘어남·위조·만료
- `AuthApiTest` (3): 가입 `loginId` 형식 400 `errors`, 가입 72바이트 초과 400 `errors`, 만료 access 헤더를 붙인 재발급 200

## Verification
- `./gradlew compileJava compileTestJava` 성공 (Boot 4 패키지·API 확인: `PathPatternRequestMatcher`, `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`, `org.testcontainers.postgresql.PostgreSQLContainer`, `MockMvcTester`).
- 읽기 대조: `AuthService` 의 ①~⑤ 주석이 spec 동작 흐름과 일치. 72바이트 초과는 가입에서 `@MaxUtf8Bytes` 400, 로그인에서 BCrypt 비교 전 필터로 401. 유예는 `shortenExpiry` 가 더 이른 값을 남긴다. 공개 경로는 `BearerTokenResolver` 가 헤더를 읽지 않는다.
- 테스트는 실행하지 않았다(build 규칙). 실행은 Docker Desktop 을 켠 뒤 `/beaver:test` 또는 `./gradlew test`.

## Remaining Issues
- 만료된 refresh 행을 지우는 배치가 없다 — 행이 계속 쌓인다(spec 범위 밖으로 합의).
- PostgreSQL 이미지는 `postgres:18-alpine`(존재가 확실한 안정 버전). 19 로 올릴지는 사용자 판단.

## Modification - 261211-1

### Change summary
패키지 구조를 **모듈 → 계층** 형태로 바꿨다(사용자 요청). 최상위 패키지를 `com.example.board` → `com.example` 로 올리고, 회원가입·로그인·재발급을 `user` 모듈에 모았다. 클래스 이름을 모듈에 맞췄다: `AuthController` → `UserController`, `AuthService` → `UserService`. Swagger 태그 `회원 인증` → `회원`. API 경로(`/api/v1/auth/**`)·엔티티·테이블·동작은 그대로다.

### Changed files
| 이전 | 이후 |
|---|---|
| `com/example/board/auth/AuthController.java` | `com/example/user/controller/UserController.java` |
| `com/example/board/auth/AuthService.java` | `com/example/user/service/UserService.java` |
| `com/example/board/user/User.java`, `auth/RefreshToken.java` | `com/example/user/entity/` |
| `com/example/board/user/UserRepository.java`, `auth/RefreshTokenRepository.java` | `com/example/user/repository/` |
| `com/example/board/auth/TokenProvider.java`, `TokenHash.java` | `com/example/user/security/` |
| `com/example/board/auth/dto/*` | `com/example/user/dto/*` |
| `com/example/board/BoardApplication.java` | `com/example/BoardApplication.java` |
| `com/example/board/common/**` | `com/example/common/**` |
| 테스트 `auth/AuthServiceTest`, `auth/AuthApiTest` | `user/service/UserServiceTest`, `user/controller/UserControllerTest` |
| 테스트 `support/*` | `com/example/support/*` |

`AGENTS.md` · `docs/` · `README.md` 를 같은 구조와 용어(모듈 · 계층 · 공통)로 고쳤다.

### Tests written
새 테스트 없음 — 기존 15건의 위치·클래스 이름만 바뀌었다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐) — `/beaver:test` 또는 `./gradlew test`.

### Remaining issues
None
## Modification - 261211-2

### Change summary
이름 규칙을 바꿨다(사용자 요청). API 경로를 모듈 이름에 맞춰 `/api/v1/auth/**` → `/api/v1/user/**`. 엔티티에 `Entity` 접미사(`User` → `UserEntity`, `RefreshToken` → `RefreshTokenEntity`), DTO 에 `Dto` 접미사(`SignupRequest` → `SignupRequestDto` 등 5개). `SecurityConfig` 공개 경로는 `/api/v1/user/**` 통째가 아니라 `signup` · `login` · `refresh` 세 경로만 연다. 테이블 이름(`users`, `refresh_tokens`)과 동작은 그대로다.

### Changed files
`user/entity/UserEntity.java`, `user/entity/RefreshTokenEntity.java`, `user/dto/*Dto.java`(5), `user/controller/UserController.java`, `user/service/UserService.java`, `user/repository/*`, `user/security/TokenProvider.java`, `common/config/SecurityConfig.java`, 테스트 `user/service/UserServiceTest.java`, `user/controller/UserControllerTest.java`. spec 의 진입점 경로, `AGENTS.md` · `docs/` · `README.md` 의 이름 규칙과 API 표.

### Tests written
새 테스트 없음 — 기존 15건의 경로·클래스 이름만 바뀌었다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-3

### Change summary
DTO 를 **기능 1개 = 파일 1개** 로 묶었다(사용자 요청). `SignupDto` · `LoginDto` · `TokenRefreshDto` 바깥 클래스 안에 각 기능의 `…RequestDto` / `…ResponseDto` record 를 둔다. 로그인·재발급이 같이 쓰던 `TokenResponseDto` 는 `LoginResponseDto` 와 `TokenRefreshResponseDto` 로 나눴다(모양이 같아도 기능마다 따로). `UserService` 는 발급 결과를 내부 record `IssuedTokens` 로 받아 각 응답 DTO 로 옮겨 담는다. 동작·응답 JSON 은 그대로다.

### Changed files
`user/dto/SignupDto.java` · `LoginDto.java` · `TokenRefreshDto.java`(신규, 기존 DTO 파일 5개 삭제), `user/service/UserService.java`, `user/controller/UserController.java`, 테스트 `UserServiceTest` · `UserControllerTest`(import·타입 이름).

### Tests written
새 테스트 없음 — 기존 15건의 타입 이름만 바뀌었다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-4

### Change summary
앱 이름을 `relearn` 으로 정했다(사용자 선택). 최상위 패키지 `com.example` → `com.example.relearn`, 메인 클래스 `BoardApplication` → `RelearnApplication`, Gradle `rootProject.name`·`spring.application.name`·로컬 DB(이름·계정·컨테이너·볼륨)·Swagger 제목을 `relearn` 으로 맞췄다. "board" 는 이제 모듈 이름으로만 쓴다. 동작·API 경로는 그대로다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-5

### Change summary
최상위 패키지에서 Initializr 자리 이름 `example` 을 뺐다(사용자 선택): `com.example.relearn` → `com.relearn`, Gradle `group` 도 `com.relearn`. 소스 경로는 `src/{main,test}/java/com/relearn/`. 동작은 그대로다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-6

### Change summary
모듈당 controller·service 가 1개씩이라 `controller/` · `service/` 폴더를 없애고 모듈 바로 아래 두었다(사용자 요청): `user/UserController.java`, `user/UserService.java`, `board/BoardController.java`, `board/BoardService.java`. 테스트도 `user/UserServiceTest.java` 처럼 대상과 같은 패키지로 옮겼다. repository · entity · dto · security 는 여러 개가 될 수 있어 하위 패키지로 둔다. 동작은 그대로다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-7

### Change summary
DB 접근에 **헥사고날(포트·어댑터)** 을 넣었다(사용자 요청: 범위 DB 만, 순수 객체 분리, interface 폴더 따로, 폴더 이름 복수형).
- 서비스는 `interfaces/<대상>RepositoryInterface` 와 `models/` 의 순수 record(`User`, `RefreshToken`, `Post`)만 안다.
- `repositories/<대상>Repository`(구현, `@Repository`)가 `repositories/<대상>JpaRepository`(Spring Data)로 읽고 쓰며 `entities/<대상>Entity` ↔ 모델을 바꾼다. 엔티티는 저장소 구현 밖으로 나가지 않는다.
- 상태 변경은 모델 메서드가 새 값을 돌려주고 서비스가 `save` 로 넘긴다(`post.update`, `token.shortenExpiry`). 수정일이 필요한 게시글 수정은 저장소 구현이 `saveAndFlush`. 목록의 최신순 고정은 저장소 구현의 `findAllLatestFirst` 로 옮겼다.
- 패키지 이름을 복수형으로: `dto`→`dtos`, `entity`→`entities`, `repository`→`repositories`, 신규 `interfaces`, `models`, `common/entities`.
- 응답 DTO 의 `from(...)` 은 엔티티 대신 모델을 받는다. API·응답 JSON·동작은 그대로다.

### Tests written
새 테스트 없음 — 기존 24건을 저장소 interface 기준으로 고쳐 썼다(준비·확인은 interface, 행 수만 JpaRepository).

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-8

### Change summary
- **models 제거**(사용자 선택 B): 저장소 interface 가 엔티티를 그대로 주고받는다. 모델에 있던 판단 메서드(`isWrittenBy`, `isUsableAt`, `shortenExpiry`)는 없애고 판단을 service 로 옮겼다(엔티티 getter 로 비교). 엔티티에는 생성 팩토리와 값 변경 메서드(`update`, `changeExpiresAt`)만 남는다. 응답 DTO `from(...)` 은 다시 엔티티를 받는다.
- **DB 오류는 저장소 구현에서**(사용자 요청): 모든 저장소 구현 메서드를 try/catch(`DataAccessException`)로 감싸, `uk_users_login_id` 위반은 409 "이미 사용 중인 아이디입니다.", 나머지는 500 통일 문구(`common/exception/RepositoryErrors`). 쓰기는 `saveAndFlush`/`flush` 로 그 자리에서 반영해 오류가 try 안에서 나게 했다. `GlobalExceptionHandler` 의 `DataIntegrityViolationException` → 409 처리는 지웠다. "없음" 판정(404/401)은 기능마다 뜻이 달라 service 에 남겼다.
- 덤: 이전 import 자동 정리가 주석 속 이름을 보고 넣은 쓸데없는 import 2개(`SecurityConfig` ↔ `GlobalExceptionHandler`)를 지웠다.

### Tests written
새 테스트 없음 — 기존 24건을 엔티티 기준으로 고쳤다. 동시 가입 경합(제약 분기)은 spec 상 테스트 대상 아님.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-9

### Change summary
- **DTO 묶음 파일을 풀고 기능 폴더로 나눔**(사용자 요청 "묶지말고 그냥 풀자. 대신, 폴더를 한층 더 나누자"): `SignupDto` · `LoginDto` · `TokenRefreshDto`(바깥 `final class` + private 생성자 + 안쪽 record)를 지우고, `user/dtos/signup/` · `login/` · `tokenrefresh/` 아래에 record 를 파일 하나씩 뒀다. 폴더 이름은 Java 패키지 관례대로 소문자, 클래스 이름(`SignupRequestDto` 등)과 내용은 그대로라 Swagger 스키마 이름·JSON 모양은 바뀌지 않는다.
- `UserController` · `UserService` · `UserServiceTest` · `UserControllerTest` 의 import 를 새 패키지로 바꿨다. AGENTS.md · docs(api · architecture · conventions) · README 의 DTO 규칙도 맞췄다.

### Tests written
새 테스트 없음 — 구조만 바뀌고 동작은 같다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None

## Modification - 261211-10

### Change summary
- **PK 를 32자 문자열로**(사용자 요청 "pk는 string 32자로 고정하고, uuid 생성 후 -를 뺀 32글자를 사용하도록 하자"): `UserEntity.id` · `RefreshTokenEntity.id` 를 `Long`(bigint identity) → `String`(`varchar(32)`)으로 바꿨다. 값은 `common/entities/Uuid32` + `Uuid32Generator`(Hibernate `BeforeExecutionGenerator`)가 INSERT 직전에 UUID v4 에서 `-` 를 뺀 소문자 hex 로 넣는다. FK `refresh_tokens.user_id` · `posts.user_id` 도 `varchar(32)` 가 된다.
- 이어서 바뀐 곳: `UserJpaRepository` · `RefreshTokenJpaRepository` 의 id 타입, `UserRepositoryInterface.findById(String)`, `TokenProvider.createAccessToken(String userId, …)`(JWT `sub` 에 32자 id 를 그대로 넣음), `SignupResponseDto.id`.
- spec 의 결정 "회원 PK 는 bigint identity" 를 "모든 PK 는 32자 문자열" 로 바꿨다.

### Tests written
새 테스트 없음 — 기존 테스트를 32자 id 기준으로 고쳤다: 가입 응답 `id` 가 32자 hex 인지 확인, 로그인·재발급의 JWT `sub` 는 가입 응답 id 와 그대로 비교.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐). ID 생성기는 실제 INSERT 때 동작하므로 테스트 실행으로 확인해야 한다.

### Remaining issues
- `ddl-auto: update` 는 컬럼 타입을 바꾸지 않는다. 로컬 PostgreSQL 에 예전 테이블(bigint PK)이 있으면 비우고 다시 만들어야 한다(사용자가 직접 — 예: `docker compose down -v` 후 `up -d`).

## Modification - 261211-11

### Change summary
- **DTO 를 record 에서 `public final class` 로**(사용자 요청 — record 를 풀어 쓴 클래스 모양을 보고 "이런식으로 해줘"): `SignupRequestDto`/`ResponseDto` · `LoginRequestDto`/`ResponseDto` · `TokenRefreshRequestDto`/`ResponseDto` 6개를 `private final` 필드 · 모든 값을 받는 생성자 · 한 줄 getter 로 바꿨다. 응답 DTO 의 `from(엔티티)` 는 그대로.
- getter 이름은 record 식 `x()` 가 아니라 `getX()` — Jackson 3.1.8 은 일반 클래스에서 `x()` 를 속성으로 보지 않아 응답이 `{}` 가 된다(임시 코드로 확인). 요청 JSON 은 기본 생성자 없이 그 생성자로 만들어진다(매개변수 이름은 Spring Boot Gradle 플러그인의 `-parameters` 로 남음 — `javap` 로 `MethodParameters` 확인, 필드 1개짜리 `TokenRefreshRequestDto` 도 임시 코드로 역직렬화 확인).
- 검증·`@Schema` 어노테이션은 record 컴포넌트에서 필드로 옮겼다. JSON 키·검증 규칙·응답 모양은 바뀌지 않는다.
- 호출부를 getter 로 바꿨다: `UserService`(`request.getLoginId()` 등 — 내부용 `IssuedTokens` record 는 그대로), `UserServiceTest`, `UserControllerTest`.

### Tests written
새 테스트 없음 — 동작은 같다. 기존 테스트의 DTO 접근(`response.title()`, `PostListResponseDto::title` 등)을 `getX()` 로 바꿨다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
