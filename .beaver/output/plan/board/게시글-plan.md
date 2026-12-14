# Plan — 게시글

> 무엇을·왜는 [spec](../../spec/board/게시글-spec.md)에 있다. 이 문서는 **어디를, 어떻게**를 적는다.
>
> **코드를 싣는 것** ① 진입점마다 비즈니스 로직 전체 ② 계산 함수 ③ 규약만으로 예측할 수 없는 데이터 규칙·쿼리
> **싣지 않는 것** 진입점 껍데기, 입력 검증 객체, 등록·배선, 형제 코드와 같은 조회 — 따르는 패턴을 표 한 줄로 가리킨다

## 선행 조건

- [x] 회원 인증 plan 의 뼈대(빌드·설정·`SecurityConfig` 공개 경로·`GlobalExceptionHandler`·`User`)가 먼저 만들어진다 — `.beaver/output/plan/user/회원인증-plan.md` "만드는 순서" 1~4

## 파일

| 파일 | 작업 | 역할 | 코드 |
|---|---|---|---|
| `.../post/PostService.java` | 신규 | 목록·상세·등록·수정·삭제 | 아래 1 |
| `.../post/Post.java` | 신규 | 게시글 엔티티 | 생략 (`docs/data-layer.md` 템플릿 그대로) |
| `.../post/PostRepository.java` | 신규 | 작성자 함께 읽기 | 아래 3-1 |
| `.../post/PostController.java` | 신규 | 진입점 5개 | 생략 |
| `.../post/dto/CreatePostRequest.java` · `UpdatePostRequest.java` · `PostSummaryResponse.java` · `PostDetailResponse.java` | 신규 | 요청·응답 record | 생략 |
| `src/test/java/com/example/board/post/PostServiceTest.java` | 신규 | service 테스트 | 테스트 절 |
| `src/test/java/com/example/board/post/PostApiTest.java` | 신규 | HTTP 계층 테스트 | 테스트 절 |

---

## 1. 비즈니스 로직 — 진입점별 코드

`post/PostService.java`. spec 의 "동작 흐름" 번호와 주석 번호가 같다.

```java
package com.example.board.post;

/** 게시글 목록 · 상세 · 등록 · 수정 · 삭제 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private static final Sort LATEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    private static final String NOT_FOUND = "게시글을 찾을 수 없습니다.";

    private final PostRepository postRepository;
    private final UserRepository userRepository;
```

### 1-1. 게시글 목록 — `getPosts`

```java
    /** 게시글 목록 — 최신순 고정 */
    public Page<PostSummaryResponse> getPosts(Pageable pageable) {
        Pageable latestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), LATEST_FIRST); // ① 정렬 고정
        return postRepository.findAllBy(latestFirst)                                                           // ② 목록 조회
                .map(PostSummaryResponse::from);                                                               // ③ 목록 반환
    }
```

### 1-2. 게시글 상세 — `getPost`

```java
    /** 게시글 상세 */
    public PostDetailResponse getPost(Long id) {
        Post post = postRepository.findWithAuthorById(id)                                   // ① 글 찾기
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NOT_FOUND));
        return PostDetailResponse.from(post);                                               // ② 상세 반환
    }
```

### 1-3. 게시글 등록 — `create`

```java
    /** 게시글 등록 */
    @Transactional
    public PostDetailResponse create(Long userId, CreatePostRequest request) {
        User author = userRepository.findById(userId)                                       // ① 작성자 찾기
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "회원 정보를 찾을 수 없습니다."));
        Post post = postRepository.save(Post.create(author, request.title(), request.content())); // ② 글 저장
        return PostDetailResponse.from(post);                                               // ③ 상세 반환 (Location 은 controller)
    }
```

### 1-4. 게시글 수정 — `update`

변경 감지는 커밋 때 UPDATE 하므로, 그 전에 응답을 만들면 `updatedAt` 이 옛 값이다 — `flush()` 로 먼저 반영한다.

```java
    /** 게시글 수정 — 작성자 본인만 */
    @Transactional
    public PostDetailResponse update(Long userId, Long id, UpdatePostRequest request) {
        Post post = postRepository.findWithAuthorById(id)                                   // ① 글 찾기
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NOT_FOUND));
        if (!post.isWrittenBy(userId)) {                                                     // ② 본인 확인
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 쓴 글만 수정할 수 있습니다.");
        }
        post.update(request.title(), request.content());                                    // ③ 내용 교체
        postRepository.flush();
        return PostDetailResponse.from(post);                                               // ④ 상세 반환
    }
```

### 1-5. 게시글 삭제 — `delete`

```java
    /** 게시글 삭제 — 작성자 본인만 */
    @Transactional
    public void delete(Long userId, Long id) {
        Post post = postRepository.findById(id)                                             // ① 글 찾기
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NOT_FOUND));
        if (!post.isWrittenBy(userId)) {                                                     // ② 본인 확인
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 쓴 글만 삭제할 수 있습니다.");
        }
        postRepository.delete(post);                                                        // ③ 글 삭제
    }
}
```

`Post.isWrittenBy(Long userId)` 는 `author.getId().equals(userId)` — LAZY 프록시의 `getId()` 는 회원 행을 읽지 않는다.

---

## 3. 데이터 규칙 — 규약만으로 예측할 수 없는 부분

### 3-1. 작성자를 함께 읽는 조회 — `post/PostRepository.java`

목록·상세 응답에 작성자 이름이 들어가므로 fetch join 이 없으면 글마다 회원 SELECT 가 한 번씩 더 나간다(N+1). 페이지 조회에는 `join fetch` JPQL 대신 `@EntityGraph` 를 쓴다 — count 쿼리를 Spring Data 가 알아서 만든다.

```java
/** 게시글 저장소 */
public interface PostRepository extends JpaRepository<Post, Long> {

    /** 목록 — 작성자 함께 */
    @EntityGraph(attributePaths = "author")
    Page<Post> findAllBy(Pageable pageable);

    /** 상세 — 작성자 함께 */
    @EntityGraph(attributePaths = "author")
    Optional<Post> findWithAuthorById(Long id);
}
```

---

## 4. 기존 패턴 그대로 — 코드 생략

| 대상 | 따르는 패턴 | 근거 |
|---|---|---|
| `Post` 엔티티 | `posts` 테이블, `author`(`@ManyToOne LAZY`, `user_id`), `title`(100), `content`(text), `create`·`update` + `isWrittenBy` | `docs/data-layer.md` "Entity Template" |
| `PostController` 5개 핸들러 | `@Tag("게시글")`. 목록 `@PageableDefault(size = 10) Pageable` → `Page<PostSummaryResponse>`, 상세 200, 등록 `ResponseEntity.created(URI.create("/api/v1/posts/" + id))`, 수정 200, 삭제 `ResponseEntity.noContent()`. 등록·수정·삭제는 `@AuthenticationPrincipal Jwt` + `@SecurityRequirement(name = "bearerAuth")` | `docs/api.md` 예시 컨트롤러 |
| `CreatePostRequest`, `UpdatePostRequest` | `title` `@NotBlank @Size(max = 100)`, `content` `@NotBlank` — 같은 모양이어도 따로 정의 | `AGENTS.md` "Validation" 예시 |
| `PostSummaryResponse(id, title, authorName, createdAt)`, `PostDetailResponse(id, title, content, authorId, authorName, createdAt, updatedAt)` | record + `from(Post)` | `docs/conventions.md` "Files / Directories" |
| 공개 경로 | `GET /api/v1/posts`, `GET /api/v1/posts/*` 는 회원 인증 plan 의 `SecurityConfig.PUBLIC_ENDPOINTS` 에 이미 있다 | `회원인증-plan.md` 3-4 |

## 테스트

spec 의 "결과" 표에서 ✓ 표시된 9건을 테스트로 옮긴다(계산 규칙 없음).

| 종류 | 대상 | 이유 |
|---|---|---|
| service (`PostServiceTest`) 6건 | 목록 정상(최신순·작성자 이름·페이지 정보), 상세 404, 수정 정상·403, 삭제 정상·403 | 본인 확인과 `@EntityGraph` 조회를 실제 DB 로 확인 |
| HTTP (`PostApiTest`) 3건 | 등록 정상(201 + `Location` + 작성자 이름), 등록 제목 검증 실패 400 `errors`, 토큰 없이 등록 401 ProblemDetail | 상태 코드·헤더·Security 응답은 HTTP 계층에서만 보인다 |

- 403 케이스는 실패 뒤 DB 의 제목·행 수가 그대로인지 확인한다.
- HTTP 테스트의 토큰은 `TokenProvider.createAccessToken(userId, Instant.now())` 로 만든다.

## 만드는 순서

1. `Post` 엔티티 → 2. `PostRepository` → 3. `PostService` → 4. DTO·`PostController` → 5. 테스트 → 6. 컴파일 확인
