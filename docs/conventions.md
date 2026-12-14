# Conventions

근거: [BoardController](../src/main/java/com/relearn/board/BoardController.java) · [UserController](../src/main/java/com/relearn/user/UserController.java) · `board/` · `user/` 의 하위 패키지
용어(모듈 · 계층 · 공통)는 [architecture.md](architecture.md) "용어" 를 따른다.

## Naming

| 대상 | 규칙 | 예 |
|---|---|---|
| 패키지 | controller·service 는 `com.relearn.<모듈>`, 그 밖은 `com.relearn.<모듈>.<계층>`, DTO 는 `com.relearn.<모듈>.dtos.<기능>`. 모두 소문자 | `com.relearn.board`, `com.relearn.board.repositories`, `com.relearn.board.dtos.postcreate` |
| 모듈 | 기능 묶음의 이름 | `user`, `board` |
| 컨트롤러 | `<Module>Controller` — 모듈당 1개 | `BoardController` |
| 서비스 | `<Module>Service` — 모듈당 1개 | `UserService` |
| 저장소 interface | `<대상>RepositoryInterface` (`interfaces/`) | `PostRepositoryInterface` |
| 저장소 구현 | `<대상>Repository` (`repositories/`, `implements` 위 interface) | `PostRepository` |
| Spring Data | `<대상>JpaRepository` (`repositories/`) | `PostJpaRepository` |
| 엔티티 | `<대상>Entity` (`entities/`) | `PostEntity`, `UserEntity`, `RefreshTokenEntity` |
| DTO 폴더 | `<기능 소문자>` — 기능 1개당 1개 (`dtos/` 아래) | `signup`, `postcreate`, `tokenrefresh` |
| 요청 DTO | `<기능>RequestDto` — 기능 폴더 안의 `final class`, 파일 1개 | `SignupRequestDto`, `PostCreateRequestDto` |
| 응답 DTO | `<기능>ResponseDto` — 기능 폴더 안의 `final class`, 파일 1개 | `LoginResponseDto`, `PostListResponseDto` |
| 설정 record | `<영역>Properties` | `JwtProperties` |
| 커스텀 제약 | 형용사·규칙명 어노테이션 + `<이름>Validator` | `MaxUtf8Bytes` / `MaxUtf8BytesValidator` |
| 테이블 | 엔티티의 복수 snake | `posts`, `refresh_tokens` |
| 컬럼 | 필드명의 snake (Hibernate 기본) | `loginId` → `login_id` |
| JSON 필드 | camelCase (Jackson 기본) | `accessToken`, `authorName` |

## Files / Directories

- Java 관례대로 public 클래스 1개 = 파일 1개, 파일명 = 클래스명.
- controller·service 는 모듈에 하나뿐이라 폴더 없이 모듈 바로 아래 둔다(`board/BoardService.java`). 여러 개가 되는 것은 `<모듈>/<계층>/`(`board/repositories/PostRepository.java`). 어느 모듈에도 속하지 않으면 `common/<역할>/`.
- 여러 개를 담는 계층 패키지는 **복수형** — `interfaces`, `repositories`, `entities`, `dtos` (selected: user — NestJS 폴더 이름과 같게). 역할 이름인 `security`, `config`, `exception`, `validation` 은 단수 그대로. `interface` 는 Java 예약어라 패키지 이름이 될 수 없어 `interfaces` 를 쓴다.
- DTO 는 `<모듈>/dtos/<기능 소문자>/` 폴더에 요청·응답 DTO 클래스를 파일 하나씩 둔다(`board/dtos/postcreate/PostCreateRequestDto.java`, → [api.md](api.md) "DTO Structure / Naming"). 기능 이름은 `<대상><동작>`(`PostCreate`) 또는 한 단어(`Signup`), 폴더 이름은 그것의 소문자(`postcreate`, `signup`). 클래스 이름은 폴더 안에서도 줄이지 않는다. 모양이 같아도 다른 기능의 DTO 를 재사용하지 않는다.
- 응답 DTO 는 엔티티를 받는 정적 팩토리 `from(엔티티)` 를 가지고, service 트랜잭션 안에서 부른다(LAZY 연관을 읽으므로).

## Routes

- 라우트는 **모듈 이름**을 따른다: 컨트롤러 클래스에 `@RequestMapping("/api/v1/<모듈>")`(`/api/v1/user`, `/api/v1/board`). 핸들러 경로도 `/` 로 시작(`@GetMapping("/{id}")`).
- CRUD 는 HTTP 메서드로 구분: 목록 `GET /api/v1/board`, 상세 `GET /api/v1/board/{id}`, 등록 `POST /api/v1/board`, 수정 `PUT /api/v1/board/{id}`(전체 교체), 삭제 `DELETE /api/v1/board/{id}`.
- CRUD 가 아닌 동작은 모듈 아래 동사 경로, 여러 단어면 kebab-case: `POST /api/v1/user/signup`, `/login`, `/refresh`.
- 페이지 파라미터는 Spring 기본 `page`(0부터) · `size`.

## Handler Input Parameters

- 본문: `@Valid @RequestBody XRequestDto request`
- 경로: `@PathVariable String id` (32자 PK)
- 목록: `@PageableDefault(size = 10) Pageable pageable`
- 로그인 회원: `@AuthenticationPrincipal Jwt jwt` (Swagger 에서 숨겨진다 — springdoc 기본)
- `Map`, `Object`, `HttpServletRequest` 를 입력으로 받지 않는다.

```java
@PutMapping("/{id}")
public PostUpdateResponseDto update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody PostUpdateRequestDto request) {
    return boardService.update(jwt.getSubject(), id, request);
}
```
