# 05. 요청 검증 · 에러 응답 · Swagger

## 요청 검증 (Bean Validation)

`spring-boot-starter-validation`을 추가하면 Jakarta Bean Validation(구현체: Hibernate Validator)을 쓸 수 있다.

### 요청 DTO에 제약 걸기

```java
public record SignupRequest(
		@NotBlank @Email @Size(max = 100)                    String email,
		@NotBlank @Size(min = 8, max = 64) @MaxUtf8Bytes(72) String password,
		@NotBlank @Size(min = 2, max = 20)                   String nickname) {
}
```

| 어노테이션 | 검사 내용 |
|---|---|
| `@NotBlank` | null, 빈 문자열, 공백만 있는 문자열 거부 |
| `@Email` | 이메일 형식 |
| `@Size(min, max)` | 문자열 길이(글자 수) |
| `@Min`, `@Max` | 숫자 범위(쿼리 파라미터 등) |
| `@MaxUtf8Bytes` | 이 프로젝트가 만든 커스텀 제약(아래) |

### 검증 실행: `@Valid`

```java
@PostMapping("/signup")
public MemberInfo signup(@Valid @RequestBody SignupRequest request) { ... }
```

JSON이 `SignupRequest`로 바뀐 직후 `@Valid`가 제약을 검사한다. 실패하면 컨트롤러 메서드는 실행되지 않고 예외가 발생한다.

| 상황 | 발생하는 예외 |
|---|---|
| `@Valid @RequestBody` 검증 실패 | `MethodArgumentNotValidException` |
| `@RequestParam`, `@PathVariable`에 붙은 제약(`@Min` 등) 실패 | `HandlerMethodValidationException` |
| JSON 문법 오류, 빈 본문, 타입 불일치 | `HttpMessageNotReadableException` |

모두 `GlobalExceptionHandler`가 400 응답으로 바꾼다.

### 커스텀 제약: `@MaxUtf8Bytes`

BCrypt는 비밀번호의 **앞 72바이트**까지만 쓴다. Spring Security는 72바이트를 넘는 입력을 예외로 거부한다. 한글은 한 글자가 UTF-8로 3바이트다. 그래서 30글자면 `@Size(max = 64)`는 통과하지만 90바이트가 되어 서버 오류(500)가 난다. 이것을 입력 단계에서 400으로 막는 제약이다.

```java
@Constraint(validatedBy = MaxUtf8BytesValidator.class)
public @interface MaxUtf8Bytes {
	int value();
	String message() default "UTF-8 기준 {value}바이트 이하여야 합니다.";
	Class<?>[] groups() default {};
	Class<? extends Payload>[] payload() default {};
}

public class MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String> {
	public boolean isValid(String value, ConstraintValidatorContext context) {
		return value == null || value.getBytes(StandardCharsets.UTF_8).length <= maxBytes;
	}
}
```

- `message`, `groups`, `payload` 세 속성은 Bean Validation 규약상 반드시 있어야 한다.
- null은 통과시킨다. 필수 여부는 `@NotBlank`의 몫이다.

로그인 쪽은 `BCryptPasswordHasher.matches()`가 72바이트를 넘는 입력을 "불일치"로 처리한다. 그래서 401이 나간다.

### 이메일 정규화

검증과는 별개로, 도메인의 `Email` 값 객체가 생성될 때 `strip().toLowerCase()`를 한다. 그래서 `Hong@Example.com`으로 가입한 뒤 `hong@example.com`으로 가입하면 중복(409)이 되고, `HONG@example.com`으로도 로그인할 수 있다.

## 에러 응답 형식

모든 에러는 같은 모양으로 내려간다.

```json
{
  "status": 400,
  "code": "INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다.",
  "errors": [
    { "field": "password", "message": "크기가 8에서 64 사이여야 합니다" },
    { "field": "email", "message": "올바른 형식의 이메일 주소여야 합니다" }
  ]
}
```

`errors`는 필드 오류가 없으면 빈 배열이다. 검증 메시지가 한국어로 나오는 이유는 이렇다. 요청에 언어 정보(`Accept-Language`)가 없으면 서버(OS)의 기본 Locale을 쓰는데, 이 PC의 기본 Locale이 한국어이기 때문이다.

### 구성 요소

| 클래스 | 위치 | 역할 |
|---|---|---|
| `ErrorType` | `common.domain` | 에러 종류(INVALID, CONFLICT …). HTTP를 모른다 |
| `ErrorCode` | `common.domain` | 응답의 `code` 값과 기본 메시지. 각각 `ErrorType`을 가진다 |
| `BusinessException` | `common.domain` | 서비스·도메인이 던지는 예외. `ErrorCode`를 담는다 |
| `ErrorResponse` | `common.adapter.in.web` | 응답 JSON 모양. `ErrorType` → HTTP 상태 코드 변환 |
| `GlobalExceptionHandler` | `common.adapter.in.web` | `@RestControllerAdvice`. 예외 종류별로 `ErrorResponse`를 만든다 |

### `@RestControllerAdvice`

`@RestControllerAdvice`를 붙인 클래스의 `@ExceptionHandler` 메서드는 **모든 컨트롤러**에서 난 예외를 처리한다.

| 예외 | 응답 |
|---|---|
| `BusinessException` | 그 예외의 `ErrorCode` (예: 409 `DUPLICATE_EMAIL`, 401 `INVALID_CREDENTIALS`) |
| `MethodArgumentNotValidException`, `HandlerMethodValidationException` | 400 `INVALID_INPUT` + 필드 오류 목록 |
| `HttpMessageNotReadableException` | 400 `INVALID_INPUT` |
| `MethodArgumentTypeMismatchException` | 400 `INVALID_INPUT` (예: 숫자 자리에 문자) |
| `MissingServletRequestParameterException` | 400 `INVALID_INPUT` (필수 쿼리 파라미터 누락) |
| `HttpMediaTypeNotSupportedException` | 415 `UNSUPPORTED_MEDIA_TYPE` (JSON이 아닌 Content-Type, 예: `curl -d`의 form 형식) |
| `NoResourceFoundException` | 404 `RESOURCE_NOT_FOUND` |
| `HttpRequestMethodNotSupportedException` | 405 `METHOD_NOT_ALLOWED` |
| `AuthenticationException` | 401 `UNAUTHORIZED` (06 문서) |
| `AccessDeniedException` | 403 `ACCESS_DENIED` |
| 그 밖의 `Exception` | 아래 설명 |

**`Exception` 핸들러가 받는 것:** 더 구체적인 타입의 핸들러가 우선하므로, 이 핸들러는 위에서 잡지 못한 예외만 받는다.

- **4xx 성격의 Spring MVC 예외:** `org.springframework.web.ErrorResponse`를 구현하고 상태 코드가 4xx인 예외다. 클라이언트 실수이므로 400 `INVALID_INPUT`으로 응답하고, 로그는 경고 수준으로 남긴다.
- **그 밖의 예외:** 진짜 서버 오류만 500 `INTERNAL_ERROR`로 응답한다. 스택트레이스는 서버 로그에만 남긴다.

`@ExceptionHandler(Exception.class)` 같은 catch-all을 두면, 원래 Spring이 알아서 4xx로 바꿔주던 예외(415, 400 등)까지 이 핸들러가 가로챈다. 그래서 위처럼 따로 나눠줘야 한다.

## Swagger (springdoc-openapi)

`springdoc-openapi-starter-webmvc-ui` 하나만 추가하면 컨트롤러를 스캔해서 OpenAPI 문서와 Swagger UI를 만든다.

- **Spring Boot 4에는 springdoc 3.x를 써야 한다.** 2.x는 Boot 3용이다.
- UI: <http://localhost:8080/swagger-ui.html>
- 문서 JSON: <http://localhost:8080/v3/api-docs>

### 설명 붙이기

| 어노테이션 | 붙이는 곳 | 효과 |
|---|---|---|
| `@Tag(name, description)` | 컨트롤러 | API 그룹 |
| `@Operation(summary, description)` | 메서드 | API 설명 |
| `@Schema(description, example)` | DTO 필드 | 필드 설명과 예시 값(Swagger의 "Try it out" 기본값) |
| `@SecurityRequirement(name = "bearerAuth")` | 메서드 | 자물쇠 아이콘. Authorize로 넣은 토큰을 보낸다 |

Bean Validation 제약(`@Size`, `@NotBlank`)은 springdoc이 읽어서 문서의 `minLength`, `required` 등으로 자동 반영한다.

### `OpenApiConfig`

- 문서 제목·버전을 정한다.
- `bearerAuth` 보안 스킴(HTTP Bearer, JWT)을 등록한다. 그래서 Swagger UI 오른쪽 위에 **Authorize** 버튼이 생긴다.
- `@CurrentMemberId` 파라미터를 문서에서 숨긴다(`SpringDocUtils...addAnnotationsToIgnore`). 클라이언트가 보내는 값이 아니라 토큰에서 꺼내는 값이기 때문이다.

## 직접 해보기

1. `docker compose up -d` 다음 `.\gradlew.bat bootRun`
2. <http://localhost:8080/swagger-ui.html> → **Auth → POST /api/auth/signup → Try it out → Execute**
3. 같은 본문으로 한 번 더 실행해서 409를 확인한다.
4. `"password": "short"`로 바꿔 실행해서 400과 `errors` 목록을 확인한다.
5. `"password"`에 한글 30자를 넣어 72바이트 제한 메시지를 확인한다.
