# Testing

JUnit 5 + AssertJ + Testcontainers(PostgreSQL) + Spring Boot Test. 근거: [IntegrationTestSupport](../src/test/java/com/relearn/support/IntegrationTestSupport.java) · [UserServiceTest](../src/test/java/com/relearn/user/UserServiceTest.java) · [BoardControllerTest](../src/test/java/com/relearn/board/BoardControllerTest.java)

## Testing Approach

- **service 테스트가 기본.** `@SpringBootTest` 로 실제 빈(service, 저장소 구현, BCrypt, JWT)을 띄우고 Testcontainers PostgreSQL 에 붙인다. 저장소·외부 연동을 mock 하지 않는다 — 저장소 구현의 쿼리와 try/catch 까지 같이 검증된다.
- 테스트 준비·확인은 **저장소 interface** 로 한다(`userRepository.save(UserEntity.create(...))`, `postRepository.findById(id)` — 필드 타입은 `UserRepositoryInterface` 등). interface 에 없는 확인(행 수 `count()`)만 `<대상>JpaRepository` 를 주입해 쓴다.
- **HTTP 계층 테스트는 HTTP 에서만 보이는 것만** — Security 401/403 응답, 검증 실패 400 의 `errors` 모양, 공개 경로의 토큰 무시, 상태 코드·`Location` 헤더. `@SpringBootTest` + `@AutoConfigureMockMvc`(Boot 4 패키지 `org.springframework.boot.webmvc.test.autoconfigure`) + `MockMvcTester`.
- 공통 부모 클래스(`support/IntegrationTestSupport`)가 `@SpringBootTest` + `@AutoConfigureMockMvc` + `@Import(TestcontainersConfiguration.class)` 를 갖고, service 테스트와 HTTP 테스트가 모두 상속한다 — 어노테이션이 같아야 컨텍스트와 컨테이너를 한 번만 띄운다. 매 테스트 전 `TRUNCATE TABLE posts, refresh_tokens, users CASCADE` 로 데이터를 비운다(새 테이블을 만들면 이 목록에 추가).
- HTTP 테스트의 access 토큰은 `TokenProvider.createAccessToken(userId, Instant.now())` 로 직접 만든다.
- 테스트 컨테이너: `@Bean @ServiceConnection PostgreSQLContainer` — datasource 설정을 컨테이너로 자동 교체한다. 개발 DB(compose.yaml)는 건드리지 않는다.

## Location · Structure

테스트 대상과 같은 패키지에 둔다.
- `src/test/java/com/relearn/<모듈>/<Module>ServiceTest.java` — 비즈니스 규칙
- `src/test/java/com/relearn/<모듈>/<Module>ControllerTest.java` — HTTP 계층 전용 사항
- `src/test/java/com/relearn/support/` — 테스트 공통(Testcontainers 설정, 공통 부모)
- 메서드 이름은 한국어 문장(`아이디가_중복이면_409`) — 무엇을 확인하는지가 이름이다.
- 케이스는 spec 결과표의 ✓ 행만 만든다(행 1개 = 테스트 1개). 형식적인 커버리지용 테스트는 만들지 않는다.

## Strength Rules

상태 코드나 "예외가 났다"만 보지 않는다.

### [SUCCESS]
- 반환값의 필드를 단언하고, **DB 에 실제로 저장된 값**을 저장소 interface 로 다시 읽어 확인한다(예: `userRepository.findByLoginId(...)` 의 `getPassword()` 가 평문이 아니고 `passwordEncoder.matches` 가 참).
- 토큰은 앱의 `JwtDecoder` 로 다시 검증해 `sub` 를 확인한다.

### [FAIL:*]
- 던져진 `ResponseStatusException` 의 `getStatusCode()` 와 `getReason()` 을 단언한다.
- 실패 뒤 **데이터가 바뀌지 않았음**을 확인한다(예: 남의 글 수정 실패 후 제목이 그대로, 중복 가입 실패 후 행 수 그대로).

## Data-Access Smoke

Hibernate 는 연결 없이 JPQL·메타데이터를 검증하는 가벼운 API 가 없으므로 **실 DB 대체 방식**(Testcontainers)을 쓴다. service 테스트가 저장소를 mock 하지 않고 실제 PostgreSQL 에 쿼리를 날리므로, 파생 쿼리 이름·`@Query` JPQL·`@EntityGraph`·연관 매핑 오류가 service 테스트에서 바로 드러난다. 따라서 별도 smoke suite 는 두지 않는다.

- 규칙: 저장소 interface 를 mock 한 테스트만으로 데이터 접근 메서드를 커버하지 않는다. 저장소 interface 에 메서드를 추가하면 그 메서드를 부르는 service 테스트가 최소 1개 있어야 한다.
- 부팅 시 `@Query` JPQL 은 애플리케이션 컨텍스트 생성 단계에서 검증된다 — 컨텍스트가 안 뜨면 테스트 전체가 실패한다.

## Execution

- 전체: `./gradlew test` (PowerShell: `.\gradlew.bat test`)
- 단일: `./gradlew test --tests "*BoardServiceTest*"`
- 컴파일만: `./gradlew compileJava compileTestJava`
- **Docker Desktop 이 켜져 있어야 한다**(Testcontainers).
- build 단계는 테스트를 작성만 하고 실행하지 않는다. 실행은 `/beaver:test` 또는 사용자의 `./gradlew test`.

## Handling Regression Test Failures

현재 기능과 무관한 테스트가 실패해도 넘기지 않는다: 원인 분석 → 규약 위반이면 고친다 → 판단이 애매하면 사용자에게 묻는다.
