# Plan — 회원 인증

> 무엇을·왜는 [spec](../../spec/user/회원인증-spec.md)에 있다. 이 문서는 **어디를, 어떻게**를 적는다.
>
> **코드를 싣는 것** ① 진입점마다 비즈니스 로직 전체 ② 계산 함수 ③ 규약만으로 예측할 수 없는 데이터 규칙·쿼리
> **싣지 않는 것** 진입점 껍데기, 입력 검증 객체, 등록·배선, 형제 코드와 같은 조회 — 따르는 패턴을 표 한 줄로 가리킨다

신규 프로젝트라 형제 코드가 없다. "기존 패턴"은 `AGENTS.md` / `docs/*.md` 의 표준 템플릿을 근거로 든다. 프로젝트 뼈대(빌드·설정·보안·전역 예외 처리)도 이 plan 의 첫 단위로 함께 만든다 — 게시글 plan 이 그 위에 올라간다.

## 선행 조건

- [x] Java 25 (Temurin 25.0.5.1 LTS) 설치됨
- [x] Docker 28 설치됨 — 테스트(Testcontainers)와 로컬 DB 에 필요. 실행은 사용자 몫
- [x] Gradle Wrapper — 직전 커밋의 wrapper 파일(`gradlew`, `gradlew.bat`, `gradle/wrapper/*`, Gradle 9.9.3)을 `git checkout HEAD -- …` 로 꺼내 쓴다. 코드가 아닌 빌드 도구라 버린 Spring 코드와 무관

## 파일

| 파일 | 작업 | 역할 | 코드 |
|---|---|---|---|
| `settings.gradle` | 신규 | `rootProject.name = 'board'` | 생략 |
| `build.gradle` | 신규 | 의존성 | 아래 3-1 |
| `compose.yaml` | 신규 | 로컬 PostgreSQL | 아래 3-2 |
| `src/main/resources/application.yml` | 신규 | DB·JPA·ProblemDetail·페이지·JWT 설정 | 아래 3-2 |
| `.env.example` | 신규 | 덮어쓸 환경변수 목록 | 생략 |
| `src/main/java/com/example/board/BoardApplication.java` | 신규 | 진입점 | 생략 |
| `.../common/config/JwtProperties.java` | 신규 | `app.jwt.*` 설정 record | 아래 3-3 |
| `.../common/config/SecurityConfig.java` | 신규 | 필터 체인, JWT 인코더·디코더, 공개 경로 토큰 무시, BCrypt | 아래 3-4 |
| `.../common/config/JpaConfig.java` | 신규 | `@EnableJpaAuditing` | 생략 |
| `.../common/config/OpenApiConfig.java` | 신규 | `bearerAuth` 보안 스킴 | 생략 |
| `.../common/exception/GlobalExceptionHandler.java` | 신규 | ProblemDetail 통일 | 아래 3-5 |
| `.../common/entity/BaseTimeEntity.java` | 신규 | 생성·수정일 | 생략 |
| `.../common/validation/MaxUtf8Bytes.java` + `MaxUtf8BytesValidator.java` | 신규 | UTF-8 바이트 상한 제약 | 생략 |
| `.../user/User.java` | 신규 | 회원 엔티티 | 생략 |
| `.../user/UserRepository.java` | 신규 | `findByLoginId`, `existsByLoginId` | 생략 |
| `.../auth/AuthService.java` | 신규 | 가입·로그인·재발급 | 아래 1 |
| `.../auth/RefreshToken.java` | 신규 | refresh 행 + 유예 규칙 | 아래 3-6 |
| `.../auth/RefreshTokenRepository.java` | 신규 | `findByTokenHash` | 생략 |
| `.../auth/TokenProvider.java` | 신규 | access JWT 발급, refresh 무작위 문자열 생성 | 아래 3-7 |
| `.../auth/TokenHash.java` | 신규 | SHA-256 hex 유틸 | 아래 3-7 |
| `.../auth/AuthController.java` | 신규 | 진입점 3개 | 생략 |
| `.../auth/dto/SignupRequest.java` · `SignupResponse.java` · `LoginRequest.java` · `RefreshRequest.java` · `TokenResponse.java` | 신규 | 요청·응답 record | 일부 (아래 4) |
| `src/test/java/com/example/board/support/TestcontainersConfiguration.java` | 신규 | `@ServiceConnection` PostgreSQL | 생략 |
| `src/test/java/com/example/board/support/IntegrationTestSupport.java` | 신규 | 공통 부모 + TRUNCATE | 아래 3-8 |
| `src/test/java/com/example/board/auth/AuthServiceTest.java` | 신규 | service 테스트 | 테스트 절 |
| `src/test/java/com/example/board/auth/AuthApiTest.java` | 신규 | HTTP 계층 테스트 | 테스트 절 |
| `README.md` | 수정 | NestJS 설명 → Spring 프로젝트 실행·API 안내 | 생략 |

---

## 1. 비즈니스 로직 — 진입점별 코드

`auth/AuthService.java`. spec 의 "동작 흐름" 번호와 주석 번호가 같다. `issueTokens` 는 로그인·재발급이 공유하는 private 메서드다.

```java
package com.example.board.auth;

/** 회원가입 · 로그인 · 토큰 재발급 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;
    private static final String LOGIN_FAILED = "아이디 또는 비밀번호가 올바르지 않습니다.";
    private static final String REFRESH_FAILED = "다시 로그인해 주세요.";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final JwtProperties jwtProperties;
```

### 1-1. 회원가입 — `signup`

동시 가입 경합은 `save` 시점(IDENTITY 라 즉시 INSERT)의 유니크 위반 → `GlobalExceptionHandler` 가 409 로 바꾼다.

```java
    /** 회원가입 */
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.existsByLoginId(request.loginId())) {                          // ① 중복 확인
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
        }
        String passwordHash = passwordEncoder.encode(request.password());                   // ② 비밀번호 해시
        User user = userRepository.save(
                User.create(request.loginId(), passwordHash, request.name(), request.birth())); // ③ 회원 저장
        return SignupResponse.from(user);                                                  // ④ 회원 반환
    }
```

### 1-2. 로그인 — `login`

72바이트 초과 비밀번호는 BCrypt 비교 전에 걸러 401 로 끝낸다(BCrypt 에 넘기면 예외 → 500).

```java
    /** 로그인 — 기기마다 refresh 행이 하나씩 생긴다 */
    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByLoginId(request.loginId())                        // ① 회원 찾기
                .filter(found -> request.password().getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES
                        && passwordEncoder.matches(request.password(), found.getPassword())) // ② 비밀번호 확인
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, LOGIN_FAILED));
        return issueTokens(user, Instant.now());                                           // ③④⑤
    }
```

### 1-3. 토큰 재발급 — `refresh`

```java
    /** 토큰 재발급 — 이전 refresh 는 유예 시간만 더 쓸 수 있다 */
    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        Instant now = Instant.now();
        RefreshToken current = refreshTokenRepository
                .findByTokenHash(TokenHash.sha256Hex(request.refreshToken()))              // ① 토큰 찾기
                .filter(token -> token.isUsableAt(now))                                    // ② 만료 확인
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, REFRESH_FAILED));
        TokenResponse response = issueTokens(current.getUser(), now);                      // ③ 새 토큰 발급
        current.shortenExpiry(now.plus(jwtProperties.refreshGracePeriod()));               // ④ 이전 토큰 유예 (변경 감지)
        return response;                                                                   // ⑤ 토큰 반환
    }

    /** access·refresh 한 쌍을 만들고 refresh 해시를 저장한다 */
    private TokenResponse issueTokens(User user, Instant now) {
        String accessToken = tokenProvider.createAccessToken(user.getId(), now);
        String refreshToken = tokenProvider.createRefreshToken();
        Instant accessExpiresAt = now.plus(jwtProperties.accessTokenTtl());
        Instant refreshExpiresAt = now.plus(jwtProperties.refreshTokenTtl());
        refreshTokenRepository.save(RefreshToken.issue(user, TokenHash.sha256Hex(refreshToken), refreshExpiresAt));
        return new TokenResponse(accessToken, refreshToken, "Bearer", accessExpiresAt, refreshExpiresAt);
    }
}
```

---

## 3. 데이터 규칙 — 규약만으로 예측할 수 없는 부분

### 3-1. 의존성 — `build.gradle`

Spring Boot 4 는 스타터가 기능별로 쪼개져 있다: MVC 는 `spring-boot-starter-webmvc`, `@AutoConfigureMockMvc` 는 `spring-boot-starter-webmvc-test`. Testcontainers 2.x 는 아티팩트 이름이 `testcontainers-<모듈>` 이다.

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '4.2.0'
    id 'io.spring.dependency-management' version '1.1.7'
}

group = 'com.example'
version = '0.0.1-SNAPSHOT'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-webmvc'
    implementation 'org.springframework.boot:spring-boot-starter-validation'
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-security'
    implementation 'org.springframework.boot:spring-boot-starter-security-oauth2-resource-server'
    implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1'
    compileOnly 'org.projectlombok:lombok'
    annotationProcessor 'org.projectlombok:lombok'
    runtimeOnly 'org.postgresql:postgresql'

    testImplementation 'org.springframework.boot:spring-boot-starter-test'
    testImplementation 'org.springframework.boot:spring-boot-starter-webmvc-test'
    testImplementation 'org.springframework.boot:spring-boot-testcontainers'
    testImplementation 'org.testcontainers:testcontainers-junit-jupiter'
    testImplementation 'org.testcontainers:testcontainers-postgresql'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}

tasks.named('test') {
    useJUnitPlatform()
}
```

### 3-2. 설정 — `application.yml`, `compose.yaml`

ProblemDetail 과 페이지 직렬화는 기본값이 꺼져 있어 명시해야 한다. 비밀값은 환경변수가 덮어쓴다.

```yaml
spring:
  application:
    name: board
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/board}
    username: ${DB_USERNAME:board}
    password: ${DB_PASSWORD:board}
  jpa:
    hibernate:
      ddl-auto: update
    open-in-view: false
  mvc:
    problemdetails:
      enabled: true
  data:
    web:
      pageable:
        serialization-mode: via-dto
        default-page-size: 10
        max-page-size: 100

app:
  jwt:
    secret: ${JWT_SECRET:local-dev-only-secret-change-me-0123456789}
    access-token-ttl: 20m
    refresh-token-ttl: 365d
    refresh-grace-period: 1m
```

```yaml
# compose.yaml — 실행: docker compose up -d / 중지: docker compose down
services:
  postgres:
    image: postgres:18-alpine
    container_name: board-postgres
    environment:
      POSTGRES_DB: board
      POSTGRES_USER: board
      POSTGRES_PASSWORD: board
    ports:
      - "5432:5432"
    volumes:
      - board-postgres-data:/var/lib/postgresql

volumes:
  board-postgres-data:
```

### 3-3. JWT 설정 — `common/config/JwtProperties.java`

HS256 키는 32바이트 이상이어야 한다 — 짧으면 첫 토큰 발급 때가 아니라 부팅 때 실패하게 한다.

```java
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl, Duration refreshGracePeriod) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret 은 UTF-8 기준 32바이트 이상이어야 합니다.");
        }
    }
}
```

### 3-4. 보안 — `common/config/SecurityConfig.java`

공개 경로에서는 Bearer 헤더를 읽지 않는다 — 기본 동작은 `permitAll` 경로라도 만료 토큰이 붙어 있으면 401 이라, 재발급이 정작 필요할 때 실패한다. Security 필터의 401·403 은 `@RestControllerAdvice` 에 닿지 않으므로 `HandlerExceptionResolver` 로 넘겨 같은 ProblemDetail 로 만든다.

```java
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    /** 로그인 없이 부를 수 있는 요청. /api/v1/auth/** 는 메서드 무관(잘못된 메서드에 401 대신 405 가 나가게) */
    private static final RequestMatcher PUBLIC_ENDPOINTS = new OrRequestMatcher(
            PathPatternRequestMatcher.withDefaults().matcher("/api/v1/auth/**"),
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/posts"),
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/v1/posts/*"),
            PathPatternRequestMatcher.withDefaults().matcher("/swagger-ui.html"),
            PathPatternRequestMatcher.withDefaults().matcher("/swagger-ui/**"),
            PathPatternRequestMatcher.withDefaults().matcher("/v3/api-docs/**"),
            PathPatternRequestMatcher.withDefaults().matcher("/error"));

    private final HandlerExceptionResolver handlerExceptionResolver;

    public SecurityConfig(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    /** URL 별 인증 규칙 */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint entryPoint = (request, response, e) -> handlerExceptionResolver.resolveException(request, response, null, e);
        AccessDeniedHandler deniedHandler = (request, response, e) -> handlerExceptionResolver.resolveException(request, response, null, e);

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth2 -> oauth2
                .bearerTokenResolver(bearerTokenResolver())
                .jwt(Customizer.withDefaults())
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(deniedHandler))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(deniedHandler));
        return http.build();
    }

    /** 공개 경로에서는 Authorization 헤더를 읽지 않는다 */
    private static BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
        return request -> PUBLIC_ENDPOINTS.matches(request) ? null : defaultResolver.resolve(request);
    }

    /** HS256 대칭키 — 발급과 검증이 같은 키를 쓴다 */
    @Bean
    public SecretKey jwtSecretKey(JwtProperties jwtProperties) {
        return new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** access 토큰 발급기 */
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return NimbusJwtEncoder.withSecretKey(jwtSecretKey).build();
    }

    /** access 토큰 검증기 — 서명과 만료만 본다 */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** 비밀번호 해시 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

### 3-5. 전역 예외 처리 — `common/exception/GlobalExceptionHandler.java`

`ResponseEntityExceptionHandler` 를 상속하면 MVC 표준 예외와 `ResponseStatusException` 은 부모가 ProblemDetail 로 만든다. 직접 다루는 것은 ① 검증 실패에 `errors` 붙이기 ② 영문 기본 문구를 한국어로 ③ 부모가 모르는 예외(유니크 위반, Security, 그 밖).

```java
/** 모든 에러 응답을 ProblemDetail 로 통일한다 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /** 검증 실패 한 건 */
    public record FieldErrorItem(String field, String message) {
    }

    /** 요청 본문 검증 실패 — errors 확장 필드 */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ex.getBody();
        body.setDetail("입력값이 올바르지 않습니다.");
        body.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorItem(error.getField(), error.getDefaultMessage()))
                .toList());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** JSON 문법 오류·빈 본문 */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "요청 본문을 읽을 수 없습니다.");
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** 경로·쿼리 값 타입 오류 (/posts/abc) */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "입력값이 올바르지 않습니다.");
        body.setProperty("errors", List.of(new FieldErrorItem(ex.getPropertyName(), "형식이 올바르지 않습니다.")));
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** 동시 요청으로 유니크 제약에 걸림 */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "이미 존재하는 데이터입니다.");
    }

    /** 토큰 없음·만료·위조 (SecurityConfig 가 넘긴다) */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
    }

    /** 권한 없음 (SecurityConfig 가 넘긴다) */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "권한이 없습니다.");
    }

    /** 처리하지 못한 나머지 — 원인은 로그로만 */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "요청을 처리하지 못했습니다.");
    }
}
```

### 3-6. refresh 행과 유예 규칙 — `auth/RefreshToken.java`

유예는 "지금 + 1분" 으로 덮어쓰지 않고 더 이른 쪽을 남긴다 — 덮어쓰면 유예 중인 토큰으로 재발급할 때마다 수명이 1분씩 늘어난다.

```java
/** 로그인한 기기 하나의 refresh 토큰 (원문 대신 해시) */
@Entity
@Table(name = "refresh_tokens",
        uniqueConstraints = @UniqueConstraint(name = "uk_refresh_tokens_token_hash", columnNames = "token_hash"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    /** 새 refresh 행 */
    public static RefreshToken issue(User user, String tokenHash, Instant expiresAt) {
        RefreshToken token = new RefreshToken();
        token.user = user;
        token.tokenHash = tokenHash;
        token.expiresAt = expiresAt;
        return token;
    }

    /** 주어진 시각에 아직 쓸 수 있는가 */
    public boolean isUsableAt(Instant now) {
        return expiresAt.isAfter(now);
    }

    /** 만료를 limit 까지 당긴다. 이미 더 이르면 그대로 둔다 */
    public void shortenExpiry(Instant limit) {
        if (expiresAt.isAfter(limit)) {
            expiresAt = limit;
        }
    }
}
```

### 3-7. 토큰 만들기 — `auth/TokenProvider.java`, `auth/TokenHash.java`

refresh 는 JWT 가 아니라 256비트 무작위 문자열이다. DB 에는 SHA-256 hex(64자)만 저장한다.

```java
/** access JWT 와 refresh 무작위 문자열을 만든다 */
@Component
@RequiredArgsConstructor
public class TokenProvider {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    /** access 토큰 — sub = 회원 번호 */
    public String createAccessToken(Long userId, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiresAt(now.plus(jwtProperties.accessTokenTtl()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /** refresh 토큰 — URL-safe Base64, 패딩 없음 */
    public String createRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
```

```java
/** 토큰 해시 */
public final class TokenHash {

    private TokenHash() {
    }

    /** SHA-256 hex (64자) */
    public static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
```

### 3-8. 테스트 공통 부모 — `support/IntegrationTestSupport.java`

service 테스트와 HTTP 테스트가 같은 컨텍스트를 쓰도록 둘 다 이 클래스를 상속한다(어노테이션이 같아야 컨텍스트 캐시가 하나). 테이블은 FK 때문에 한 문장으로 같이 비운다.

```java
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("TRUNCATE TABLE posts, refresh_tokens, users RESTART IDENTITY CASCADE");
    }
}
```

---

## 4. 기존 패턴 그대로 — 코드 생략

| 대상 | 따르는 패턴 | 근거 |
|---|---|---|
| `AuthController` 3개 핸들러 | `@Tag("회원 인증")`, `@Operation(summary)`, 입력 `@Valid @RequestBody`. 가입은 `ResponseEntity.status(CREATED).body(…)`(조회 주소가 없어 `Location` 없음), 로그인·재발급은 200 | `docs/api.md` "Documentation Annotation Order" |
| `User` 엔티티 | `users` 테이블, `loginId`(20, `uk_users_login_id`), `password`(100), `name`(50), `birth`(`LocalDate`), `BaseTimeEntity` 상속, `create(...)` 정적 팩토리 | `docs/data-layer.md` "Entity Template" |
| `UserRepository`, `RefreshTokenRepository` | Spring Data 파생 쿼리(`findByLoginId`, `existsByLoginId`, `findByTokenHash`) | `docs/data-layer.md` "Repository / DAO Rules" |
| `SignupRequest` | `loginId` `@Pattern("^[a-z0-9]{4,20}$")`, `password` `@Size(8,64)` + `@MaxUtf8Bytes(72)`, `name` `@NotBlank @Size(max=50)`, `birth` `@NotNull @Past` — 전부 한국어 `message` | `AGENTS.md` "Validation" |
| `LoginRequest`, `RefreshRequest` | `@NotBlank` 만 | `AGENTS.md` "Validation" |
| `SignupResponse(id, loginId, name, birth)`, `TokenResponse(accessToken, refreshToken, tokenType, accessTokenExpiresAt, refreshTokenExpiresAt)` | record + `from(엔티티)` | `docs/conventions.md` "Files / Directories" |
| `MaxUtf8Bytes` | `@Constraint` + `ConstraintValidator`, null 통과 | `AGENTS.md` "Validation" |
| `BaseTimeEntity`, `JpaConfig` | `@MappedSuperclass` + Auditing(`LocalDateTime createdAt/updatedAt`) | `docs/data-layer.md` "Entity / Model Rules" |
| `OpenApiConfig` | `OpenAPI` 빈에 `bearerAuth`(HTTP bearer, JWT) 스킴 등록 | `docs/api.md` |
| `TestcontainersConfiguration` | `@Bean @ServiceConnection PostgreSQLContainer("postgres:18-alpine")` | `docs/testing.md` "Testing Approach" |

## 테스트

spec 의 "결과" 표에서 ✓ 표시된 15건을 테스트로 옮긴다(계산 규칙 없음). 아래는 어느 파일에 두는지만 적는다.

| 종류 | 대상 | 이유 |
|---|---|---|
| service (`AuthServiceTest`) 12건 | 가입 정상·중복, 로그인 5건, 재발급 정상·유예 재사용·유예 안 늘어남·위조·만료 | 비즈니스 규칙과 실제 DB 매핑(`findByTokenHash`, 유니크)을 함께 확인 |
| HTTP (`AuthApiTest`) 3건 | 가입 `loginId` 형식 오류 400, 가입 72바이트 초과 400, 만료 access 헤더를 붙인 재발급 200 | 검증·공개 경로 토큰 무시는 컨트롤러·필터 계층에서만 보인다 |

- 만료 refresh 케이스는 `RefreshToken.issue(user, hash, 과거 시각)` 을 직접 저장해 만든다.
- 만료 access 케이스는 `JwtEncoder` 로 `expiresAt` 이 과거인 토큰을 직접 만든다.
- 정상 가입은 저장된 `password` 가 원문과 다르고 `passwordEncoder.matches` 가 참인지까지 본다.

## 만드는 순서

1. Gradle Wrapper 꺼내기 → `settings.gradle`·`build.gradle`·`compose.yaml`·`application.yml`·`.env.example` → 2. `common/`(설정·예외 처리·`BaseTimeEntity`·검증 제약) → 3. `user/` 엔티티·repository → 4. `auth/` 엔티티·repository·`TokenHash`·`TokenProvider` → 5. `AuthService` → 6. DTO·`AuthController` → 7. 테스트 지원 클래스와 테스트 → 8. 컴파일 확인(`./gradlew compileJava compileTestJava`)
