# API & Docs

springdoc-openapi 3 (`springdoc-openapi-starter-webmvc-ui`). UI `/swagger-ui.html`, 문서 JSON `/v3/api-docs`. 근거: [BoardController](../src/main/java/com/relearn/board/BoardController.java) · [OpenApiConfig](../src/main/java/com/relearn/common/config/OpenApiConfig.java)

## Documentation Annotation Order

클래스: `@Tag` → `@RestController` → `@RequestMapping` → `@RequiredArgsConstructor`
메서드: HTTP 매핑 → `@Operation(summary)` → (인증 필요 시) `@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)`

```java
/** 게시판 API */
@Tag(name = "게시판")
@RestController
@RequestMapping("/api/v1/board")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    /** 게시글 등록 */
    @PostMapping
    @Operation(summary = "게시글 등록")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<PostCreateResponseDto> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PostCreateRequestDto request) {
        PostCreateResponseDto response = boardService.create(jwt.getSubject(), request);
        return ResponseEntity.created(URI.create("/api/v1/board/" + response.getId())).body(response);
    }
}
```

- 에러 응답 스키마는 핸들러마다 적지 않는다 — 전부 ProblemDetail 이다(docs/error-handling.md).
- `bearerAuth` 보안 스킴은 `common/config/OpenApiConfig` 에서 한 번 등록하고, 이름은 상수 `OpenApiConfig.BEARER_AUTH` 로 참조한다(HTTP bearer, JWT).

## Imports / Common Response Types

- 성공 응답은 각 모듈 `dtos/` 의 응답 DTO 를 그대로 반환한다. 공통 래퍼 없음.
- 목록은 `org.springframework.data.domain.Page<XListResponseDto>` (VIA_DTO 직렬화).
- 에러는 `org.springframework.http.ProblemDetail`.

## Method Comments (Javadoc)

- 모든 public 클래스·메서드에 한 줄 Javadoc(한국어) — "이게 뭔지" 명칭 수준(`/** 게시글 등록 */`). DTO 의 한 줄 getter(`getTitle()`)는 생략한다.
- 코드만 봐서는 모르는 제약(트랜잭션 의존, 호출 순서, 불변식)만 상세히 쓴다. 프레임워크 동작 해설·설계 이력은 쓰지 않는다.

## DTO Structure / Naming

**기능 1개 = 폴더 1개, 클래스 1개 = 파일 1개.** `<모듈>/dtos/<기능 소문자>/` 안에 그 기능의 요청·응답 DTO 클래스를 파일 하나씩 둔다.

| 이름 | 무엇 | 예 |
|---|---|---|
| `<기능 소문자>/` | 기능 폴더(패키지) — 기능 이름을 소문자로 붙여 쓴다(Java 패키지 관례) | `signup/`, `postcreate/`, `tokenrefresh/` |
| `<기능>RequestDto` | 요청 본문 클래스 + 필드 검증 어노테이션 | `SignupRequestDto`, `PostUpdateRequestDto` |
| `<기능>ResponseDto` | 응답 본문 클래스 + `from(엔티티)` 정적 팩토리 | `PostListResponseDto`, `LoginResponseDto` |

| 모듈 | 폴더 | 파일 |
|---|---|---|
| user | `dtos/signup/` | `SignupRequestDto`, `SignupResponseDto` |
| user | `dtos/login/` | `LoginRequestDto`, `LoginResponseDto` |
| user | `dtos/tokenrefresh/` | `TokenRefreshRequestDto`, `TokenRefreshResponseDto` |
| board | `dtos/postlist/` | `PostListResponseDto` (목록 항목) |
| board | `dtos/postdetail/` | `PostDetailResponseDto` |
| board | `dtos/postcreate/` | `PostCreateRequestDto`, `PostCreateResponseDto` |
| board | `dtos/postupdate/` | `PostUpdateRequestDto`, `PostUpdateResponseDto` |

- 클래스 이름은 폴더 안에서도 기능 이름을 다 붙인다(`RequestDto` 로 줄이지 않음). springdoc 은 기본 설정(`springdoc.use-fqn: false`)에서 스키마 이름을 패키지 없이 클래스 이름으로 만들므로, 이름이 겹치면 문서에서 서로 덮어쓴다.
- 쓰는 쪽은 기능 폴더에서 import 한다(`import com.relearn.user.dtos.signup.SignupRequestDto;`).
- 응답 DTO 의 `from(...)` 은 엔티티(`UserEntity`, `PostEntity`)를 받는다 — 엔티티를 응답으로 그대로 내보내지 않고 반드시 DTO 로 옮긴다.
- 모양이 같아도 다른 기능의 DTO 를 재사용하지 않는다 — 로그인·재발급 응답, 상세·등록·수정 응답은 각각 따로 있다.

- 필드 설명이 필요하면 필드에 `@Schema(description = "...")`.

## DTO Class Shape

DTO 는 record 가 아니라 `public final class` 로 쓴다 `(selected: user — 필드·생성자·getter 가 코드에 그대로 보이게)`. 담는 것은 아래 넷뿐이다.

```java
/** 게시글 목록 항목 */
public final class PostListResponseDto {

    private final String id;                // 1. private final 필드 — 만든 뒤 바뀌지 않는다
    private final String title;
    private final String authorName;
    private final LocalDateTime createdAt;

    /** 모든 값을 받는 생성자 — 보통은 {@link #from(PostEntity)} 를 쓴다 */
    public PostListResponseDto(String id, String title, String authorName, LocalDateTime createdAt) {  // 2. 생성자
        this.id = id;
        this.title = title;
        this.authorName = authorName;
        this.createdAt = createdAt;
    }

    /** 게시글 엔티티 → 목록 항목 (작성자를 함께 읽은 엔티티여야 한다) */
    public static PostListResponseDto from(PostEntity post) { /* … */ }   // 3. 응답 DTO 만 — from(엔티티)

    public String getId() { return id; }    // 4. getX() getter — 한 줄
    public String getTitle() { return title; }
    public String getAuthorName() { return authorName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
```

- **getter 이름은 `getX()`** — 응답을 JSON 으로 바꾸는 Jackson 은 일반 클래스에서 `getX()` 를 찾아 `x` 키로 쓴다. record 식 `x()` 로 쓰면 아무 필드도 못 찾아 응답이 `{}` 가 된다(Jackson 3.1.8 로 확인).
- **요청 DTO 도 같은 모양** — 기본 생성자·setter 없이, 요청 JSON 을 그 생성자로 만든다. Jackson 이 생성자 매개변수 이름과 JSON 키를 맞추는데, 매개변수 이름은 Spring Boot Gradle 플러그인이 켜는 컴파일 옵션 `-parameters` 덕에 실행 중에도 남아 있다. JSON 에 없는 키는 `null` 로 들어가고 `@NotBlank` 등이 400 으로 막는다.
- 검증(`@NotBlank` …)·`@Schema` 어노테이션은 **필드**에 붙인다.
- setter · `equals` / `hashCode` / `toString` 은 두지 않는다(쓰는 곳이 없다).
