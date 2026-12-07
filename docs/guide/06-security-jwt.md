# 06. Spring Security + JWT 로그인

## 전체 그림

```
POST /api/auth/login ──▶ LoginService ──▶ 비밀번호 확인(BCrypt) ──▶ JwtTokenIssuer(JwtEncoder) ──▶ accessToken 발급

GET /api/members/me
  Authorization: Bearer eyJ...
        │
        ▼
  Security 필터 체인
   ├─ BearerTokenAuthenticationFilter : 헤더에서 토큰 추출
   ├─ JwtDecoder                       : 서명·만료 검증 → 실패 시 401
   ├─ SecurityContext 에 인증 정보 저장 (JwtAuthenticationToken)
   └─ AuthorizationFilter              : URL 규칙 확인(permitAll / authenticated)
        │
        ▼
  DispatcherServlet → MemberController.me(@CurrentMemberId Long memberId)
```

**토큰을 검증하는 필터는 직접 만들지 않았다.** `spring-boot-starter-security-oauth2-resource-server`의 JWT 지원(`oauth2ResourceServer().jwt()`)이 위 필터들을 제공한다.

- 이름에 "OAuth2"가 들어 있지만 OAuth 로그인(구글 로그인 등)을 하는 것은 아니다.
- "Bearer JWT를 받아 검증하는 서버(Resource Server)" 기능만 쓴다.

> 인터넷 튜토리얼에는 jjwt 라이브러리로 토큰을 직접 파싱하는 `OncePerRequestFilter`를 만드는 방식이 많다. 동작은 비슷하다. 하지만 서명 검증, 만료 검사, 에러 처리 코드를 직접 책임져야 한다. 이 프로젝트는 Spring Security가 공식 제공하는 방식을 쓴다.

## `SecurityConfig` 읽기

```java
private static final RequestMatcher PUBLIC_ENDPOINTS = new OrRequestMatcher(
	PathPatternRequestMatcher.withDefaults().matcher("/api/auth/**"),
	PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/posts"),
	PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/api/posts/*"),
	PathPatternRequestMatcher.withDefaults().matcher("/swagger-ui.html"),
	PathPatternRequestMatcher.withDefaults().matcher("/swagger-ui/**"),
	PathPatternRequestMatcher.withDefaults().matcher("/v3/api-docs/**"),
	PathPatternRequestMatcher.withDefaults().matcher("/error"));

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
		.accessDeniedHandler(accessDeniedHandler))
	.exceptionHandling(exceptions -> exceptions
		.authenticationEntryPoint(entryPoint)
		.accessDeniedHandler(accessDeniedHandler));
```

| 설정 | 이유 |
|---|---|
| `csrf.disable()` | CSRF는 브라우저가 쿠키를 자동으로 보내는 점을 노린 공격이다. 이 API는 쿠키가 아니라 `Authorization` 헤더로 인증하므로 필요 없다 |
| `STATELESS` | 서버에 로그인 세션을 만들지 않는다. 매 요청마다 토큰만으로 인증한다 |
| `PUBLIC_ENDPOINTS` → `permitAll()` | 로그인 없이 허용한다. 가입·로그인, 게시글 조회(다음 단계), Swagger, `/error` |
| `anyRequest().authenticated()` | 나머지는 유효한 토큰이 있어야 한다 |
| `.bearerTokenResolver(...)` | 공개 경로에서는 `Authorization` 헤더를 읽지 않는다(아래 설명) |
| `.jwt(withDefaults())` | 아래 `JwtDecoder` 빈으로 토큰을 검증한다 |

- **규칙은 위에서부터 순서대로 검사**하고, 처음 맞는 규칙을 적용한다.
- `/api/auth/**`는 HTTP 메서드와 상관없이 연다. 메서드까지 제한하면 `GET /api/auth/signup`처럼 메서드만 틀린 요청에 405 대신 "인증이 필요합니다(401)"가 나가 혼란스럽다.
- `/error`를 열어둔 이유: Spring Boot는 처리되지 않은 오류를 `/error`로 다시 보낸다. 이 경로가 막혀 있으면 원래 오류 대신 401이 나간다.

### 공개 경로에서는 토큰을 무시한다 (`BearerTokenResolver`)

**기본 동작에는 함정이 있다.** `permitAll()` 경로라도 `Authorization` 헤더에 **잘못되거나 만료된 토큰**이 들어 있으면, 토큰 검증 필터가 먼저 401을 낸다.

이것이 문제가 되는 경우가 있다. 프론트엔드는 보통 저장해 둔 토큰을 모든 요청에 자동으로 붙인다. 그러면 토큰이 만료(1시간)된 뒤에는 **로그인 API조차 401**이 되어 다시 로그인할 수 없다.

그래서 공개 경로에서는 헤더에서 토큰을 꺼내지 않도록 했다.

```java
private static BearerTokenResolver bearerTokenResolver() {
	DefaultBearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
	return request -> PUBLIC_ENDPOINTS.matches(request) ? null : defaultResolver.resolve(request);
}
```

토큰을 `null`로 돌려주면 그 요청은 "토큰 없음"으로 취급된다. 공개 경로라서 그대로 통과한다.

## 토큰 발급과 검증은 같은 키를 쓴다 (HS256)

```java
@Bean SecretKey jwtSecretKey(JwtProperties p) { return new SecretKeySpec(p.secret().getBytes(UTF_8), "HmacSHA256"); }
@Bean JwtEncoder jwtEncoder(SecretKey key)   { return NimbusJwtEncoder.withSecretKey(key).build(); }
@Bean JwtDecoder jwtDecoder(SecretKey key)   { return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build(); }
```

- **HS256은 대칭키 방식이다.** 서명할 때와 검증할 때 같은 비밀키를 쓴다. 키를 아는 서버만 유효한 토큰을 만들 수 있다.
- **키 길이:** HS256은 256비트(32바이트) 이상의 키가 필요하다. `JwtProperties`가 시작 시점에 이를 검사하고, 짧으면 앱이 뜨지 않는다.
- **키 값:** `application.yml`의 기본값은 로컬 개발 전용이다. 다른 환경에서는 환경변수로 바꾼다.

  ```powershell
  $env:JWT_SECRET = "충분히-길고-무작위인-값으로-바꾼다-32바이트-이상"; .\gradlew.bat bootRun
  ```

- `JwtDecoder`가 검사하는 것: 서명이 맞는지, 만료 시각(`exp`)이 지나지 않았는지.

## 토큰 발급: `JwtTokenIssuer`

```java
JwtClaimsSet claims = JwtClaimsSet.builder()
	.subject(String.valueOf(memberId))   // sub: 회원 id
	.issuedAt(now)                       // iat: 발급 시각
	.expiresAt(now.plus(expiration))     // exp: 만료 시각 (1시간)
	.build();
JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
```

JWT는 `헤더.내용.서명` 세 부분을 Base64URL로 인코딩한 문자열이다. **내용은 암호화되지 않는다.** 누구나 디코딩해서 볼 수 있으므로 비밀번호 같은 민감 정보를 넣으면 안 된다. 이 프로젝트는 회원 id만 넣는다.

헥사고날 관점에서 `JwtTokenIssuer`는 `TokenIssuer` 포트의 어댑터일 뿐이다. `LoginService`는 JWT라는 것을 모르고 `tokenIssuer.issue(memberId)`만 호출한다.

## 로그인 로직: `LoginService`

```java
Member member = loadMemberPort.findByEmail(new Email(command.email()))
	.filter(found -> passwordHasher.matches(command.rawPassword(), found.getPasswordHash()))
	.orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
```

**이메일이 없는 경우와 비밀번호가 틀린 경우를 같은 에러로 처리한다.** 둘을 구분하면 응답만 보고 "이 이메일은 가입되어 있다"는 사실을 알아낼 수 있기 때문이다.

## 401/403도 같은 에러 형식으로

Security 필터는 컨트롤러보다 앞에서 실행된다. 그래서 여기서 난 인증 실패는 원래 `@RestControllerAdvice`까지 오지 않는다. 기본 동작은 본문이 빈 401과 `WWW-Authenticate` 헤더다.

이 프로젝트는 entryPoint와 accessDeniedHandler가 예외를 Spring MVC의 `HandlerExceptionResolver`에 넘기게 했다.

```java
AuthenticationEntryPoint entryPoint =
	(request, response, exception) -> handlerExceptionResolver.resolveException(request, response, null, exception);
```

그러면 `GlobalExceptionHandler`의 `@ExceptionHandler(AuthenticationException.class)`가 처리해서, 다른 에러와 같은 JSON이 나간다.

```json
{ "status": 401, "code": "UNAUTHORIZED", "message": "인증이 필요합니다.", "errors": [] }
```

## 컨트롤러에서 현재 회원 id 받기: `@CurrentMemberId`

```java
@GetMapping("/me")
public MemberInfo me(@CurrentMemberId Long memberId) {
	return getMemberInfoQuery.getMemberInfo(memberId);
}
```

- `CurrentMemberIdArgumentResolver`(`HandlerMethodArgumentResolver` 구현)가 이 파라미터를 채운다.
- 필터가 검증을 끝내고 `SecurityContext`에 넣어 둔 `JwtAuthenticationToken`을 꺼내서, 토큰의 `sub` 값을 `Long`으로 바꿔 넣는다.
- `WebConfig.addArgumentResolvers()`에서 등록한다.
- 토큰은 유효한데 그 회원이 DB에 없으면(예: `docker compose down -v`로 DB를 초기화한 경우) 서비스가 404 `MEMBER_NOT_FOUND`를 반환한다. 다시 가입하고 로그인하면 된다.

## 이번 범위에서 하지 않은 것

- **refresh token:** access token이 만료되면(1시간) 다시 로그인한다.
- **서버 측 로그아웃:** 토큰 방식은 서버에 상태가 없어서, 발급한 토큰을 만료 전에 무효화하려면 블랙리스트 같은 별도 저장소가 필요하다. 클라이언트가 토큰을 버리는 것으로 로그아웃한다.
- **권한(Role):** 모든 회원이 같은 권한이다.

## 직접 해보기

1. Swagger에서 **POST /api/auth/login** 실행 → 응답의 `accessToken` 복사
2. 오른쪽 위 **Authorize** → 토큰 붙여넣기(`Bearer ` 없이 토큰만) → Authorize
3. **GET /api/members/me** 실행 → 200
4. Authorize에서 **Logout** 후 다시 실행 → 401 JSON
5. <https://jwt.io>에 토큰을 붙여넣어 `sub`, `iat`, `exp` 확인

PowerShell로 직접 호출하려면:

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType 'application/json' -Body '{"email":"hong@example.com","password":"password1"}'; Invoke-RestMethod -Uri http://localhost:8080/api/members/me -Headers @{ Authorization = "Bearer $($login.accessToken)" }
```
