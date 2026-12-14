# Error Handling

근거: [RepositoryErrors](../src/main/java/com/relearn/common/exception/RepositoryErrors.java) · [UserRepository](../src/main/java/com/relearn/user/repositories/UserRepository.java) · [BoardService](../src/main/java/com/relearn/board/BoardService.java) · [GlobalExceptionHandler](../src/main/java/com/relearn/common/exception/GlobalExceptionHandler.java) · [SecurityConfig](../src/main/java/com/relearn/common/config/SecurityConfig.java)

## Basic Principles

- 모든 에러 응답은 **ProblemDetail**(`application/problem+json`) 하나로 통일한다.
  - `application.yml`: `spring.mvc.problemdetails.enabled: true`
  - `common/exception/GlobalExceptionHandler` — `@RestControllerAdvice` + `extends ResponseEntityExceptionHandler`. `ResponseStatusException` 과 Spring MVC 표준 예외(검증 실패, JSON 파싱 오류, 405, 415, 404 경로 없음 등)를 ProblemDetail 로 만든다.
- **에러를 만드는 자리는 둘** (selected: user):

  | 무엇 | 어디서 | 어떻게 |
  |---|---|---|
  | DB 오류 (연결 실패, 쿼리 오류, 제약 위반) | 저장소 구현 (`repositories/<대상>Repository`) | 모든 메서드 try/catch(`DataAccessException`) |
  | 비즈니스 규칙 위반 (없음, 본인 아님, 로그인 실패, 중복) | service | 판단 후 `throw` |

- 둘 다 `ResponseStatusException(상태, 한국어 사유)` 로 던진다 — 사유가 `detail` 이 된다. 커스텀 예외 계층을 만들지 않는다.
- 500 은 `detail` 을 고정 문구("요청을 처리하지 못했습니다.")로 두고 원인은 로그로만 남긴다.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "입력값이 올바르지 않습니다.",
  "instance": "/api/v1/user/signup",
  "errors": [ { "field": "loginId", "message": "아이디는 4~20자의 영문 소문자와 숫자만 쓸 수 있습니다." } ]
}
```

## Repository (Data Layer) throw Pattern

저장소 구현의 **모든 메서드**를 try/catch 로 감싼다. Spring Data 가 던지는 DB 예외는 `DataAccessException` 계열이다.

1. 제약 위반이면 **제약 이름별로 분기**해 뜻 있는 상태·문구로 바꾼다 — `RepositoryErrors.isViolationOf(e, "<제약 이름>")`.
2. 그 밖은 로그를 남기고 `throw RepositoryErrors.failed(e)` — 500 통일 문구(도메인별 문구 ❌).
3. 쓰기는 `saveAndFlush` · `flush` 로 그 자리에서 반영한다 — 트랜잭션 끝(커밋)으로 미루면 DB 오류가 try 밖에서 나서 잡을 수 없다.

```java
@Override
@Transactional
public UserEntity save(UserEntity user) {
    try {
        return userJpaRepository.saveAndFlush(user);
    } catch (DataAccessException e) {
        if (RepositoryErrors.isViolationOf(e, UK_LOGIN_ID)) {            // ① 제약 이름별 분기
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
        }
        log.error("회원 저장 실패", e);                                    // ② 나머지는 500 통일 문구
        throw RepositoryErrors.failed(e);
    }
}
```

| 제약 | 상태 | 문구 |
|---|---|---|
| `uk_users_login_id` (동시 가입 경합) | 409 | 이미 사용 중인 아이디입니다. |
| 그 밖 모든 DB 오류 | 500 | 요청을 처리하지 못했습니다. |

- 저장소는 "없음" 을 판단하지 않는다 — `Optional` 만 돌려준다. "없음" 의 뜻이 기능마다 달라서다(게시글 없음 = 404, 로그인 아이디 없음 = 401).
- 새 유니크·FK 제약을 엔티티에 선언하면 그 제약을 쓰는 저장소 구현에 분기를 추가할지 정한다(경합이 실제로 날 수 있는 제약만).

## Service (Business Layer) throw Pattern

service 가 판단하고 던진다 — 판단은 엔티티 getter 로 하고, 엔티티에 판단 메서드를 두지 않는다.

```java
PostEntity post = postRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."));

if (!post.getAuthor().getId().equals(userId)) {
    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 쓴 글만 수정할 수 있습니다.");
}
```

- 중복 가입은 service 가 먼저 `existsByLoginId` 로 확인해 409 를 던진다. 두 요청이 동시에 확인을 통과한 경합만 저장소의 제약 분기가 잡는다(같은 409·같은 문구).

## Criteria for Including errors

| 상황 | `errors` 확장 필드 |
|---|---|
| 요청 본문 필드 검증 실패(`MethodArgumentNotValidException`) | ✅ `[{field, message}]` |
| 경로·쿼리 값 타입 오류(`/api/v1/board/abc`) | ✅ 해당 파라미터 1건 |
| JSON 문법 오류·빈 본문 | ❌ `detail` 만 |
| 비즈니스 규칙 실패(중복, 본인 아님, 없음, 로그인 실패) | ❌ `detail` 만 |
| DB 오류 | ❌ `detail` 만 |

## Response Wrapper / Status Codes

- 성공 응답은 래퍼 없이 DTO 그대로 반환한다.
- 상태 코드는 controller 가 정한다.

| 경우 | 상태 |
|---|---|
| 생성 | `201` + `Location` 헤더 + 생성된 리소스 본문. 조회 API 가 없는 생성(회원가입 `POST /api/v1/user/signup`)은 가리킬 주소가 없으므로 `Location` 없이 `201` + 본문 |
| 조회 · 수정 · 동작(login/refresh) | `200` |
| 삭제 | `204` 본문 없음 |
| 검증 실패 · 형식 오류 | `400` |
| 토큰 없음·만료·위조, 로그인 실패, refresh 토큰 무효 | `401` |
| 본인 아님 | `403` |
| 리소스 없음 | `404` |
| 중복 | `409` |
| DB 오류 · 그 밖 | `500` |

- Security 계층의 401·403 은 필터에서 나므로 `@RestControllerAdvice` 에 닿지 않는다. `SecurityConfig` 의 `AuthenticationEntryPoint` / `AccessDeniedHandler` 가 `HandlerExceptionResolver` 로 넘겨 같은 ProblemDetail 형식으로 응답한다.
