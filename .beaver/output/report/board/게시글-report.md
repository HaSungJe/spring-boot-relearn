# Report — 게시글

## Feature Summary
- **Feature**: 게시글 — 목록·상세·등록·수정·삭제
- **Entry point**: `GET /api/v1/posts` · `GET /api/v1/posts/{id}` · `POST /api/v1/posts` · `PUT /api/v1/posts/{id}` · `DELETE /api/v1/posts/{id}`
- **Domain**: post

## Created/Modified/Deleted Files
| File | Change Type | Description |
|------|-----------|------|
| `src/main/java/com/example/board/post/Post.java` | created | 엔티티 + `create`·`update`·`isWrittenBy` |
| `.../post/PostRepository.java` | created | `@EntityGraph` 로 작성자 함께 읽기 |
| `.../post/PostService.java` | created | 목록(최신순 고정)·상세·등록·수정(flush 후 응답)·삭제 |
| `.../post/PostController.java` | created | 진입점 5개, 201+Location / 204 |
| `.../post/dto/*` (4) | created | 요청 2 · 응답 2 record |
| `src/test/java/com/example/board/post/PostServiceTest.java` · `PostApiTest.java` | created | 테스트 9건 |

## Tests Written
spec ✓ 행 9건 그대로.
- `PostServiceTest` (6): 목록(보낸 정렬 무시·최신순·작성자 이름·페이지 정보), 상세 404, 수정 정상·남의 글 403(내용 그대로), 삭제 정상·남의 글 403(글 그대로)
- `PostApiTest` (3): 등록 201 + `Location` + 작성자 이름, 제목 비움 400 `errors`, 토큰 없이 등록 401 ProblemDetail

## Verification
- `./gradlew compileJava compileTestJava` 성공.
- 읽기 대조: `PostService` 의 ①~④ 주석이 spec 동작 흐름과 일치. 존재 확인(404) → 본인 확인(403) 순서. 수정은 `flush()` 뒤 응답을 만들어 `updatedAt` 이 새 값이다. 공개 경로 `GET /api/v1/posts`, `/api/v1/posts/*` 는 `SecurityConfig` 에 있다.
- 테스트는 실행하지 않았다(build 규칙). 실행은 Docker Desktop 을 켠 뒤 `/beaver:test` 또는 `./gradlew test`.

## Remaining Issues
None

## Modification - 261211-1

### Change summary
패키지 구조를 **모듈 → 계층** 형태로 바꿨다(사용자 요청). 게시글 기능을 `board` 모듈(`com.example.board`)에 모았다. 클래스 이름을 모듈에 맞췄다: `PostController` → `BoardController`, `PostService` → `BoardService`. Swagger 태그 `게시글` → `게시판`. 엔티티 `Post`·저장소 `PostRepository`·테이블 `posts`·API 경로(`/api/v1/posts/**`)·동작은 그대로다.

### Changed files
| 이전 | 이후 |
|---|---|
| `com/example/board/post/PostController.java` | `com/example/board/controller/BoardController.java` |
| `com/example/board/post/PostService.java` | `com/example/board/service/BoardService.java` |
| `com/example/board/post/PostRepository.java` | `com/example/board/repository/PostRepository.java` |
| `com/example/board/post/Post.java` | `com/example/board/entity/Post.java` |
| `com/example/board/post/dto/*` | `com/example/board/dto/*` |
| 테스트 `post/PostServiceTest`, `post/PostApiTest` | `board/service/BoardServiceTest`, `board/controller/BoardControllerTest` |

### Tests written
새 테스트 없음 — 기존 9건의 위치·클래스 이름만 바뀌었다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐) — `/beaver:test` 또는 `./gradlew test`.

### Remaining issues
None
## Modification - 261211-2

### Change summary
이름 규칙을 바꿨다(사용자 요청). API 경로를 모듈 이름에 맞춰 `/api/v1/posts/**` → `/api/v1/board/**`(`Location` 헤더 포함). 엔티티 `Post` → `PostEntity`, DTO 에 `Dto` 접미사(`CreatePostRequest` → `CreatePostRequestDto` 등 4개). 테이블 `posts` 와 동작은 그대로다.

### Changed files
`board/entity/PostEntity.java`, `board/dto/*Dto.java`(4), `board/controller/BoardController.java`, `board/service/BoardService.java`, `board/repository/PostRepository.java`, `common/config/SecurityConfig.java`, 테스트 `board/service/BoardServiceTest.java`, `board/controller/BoardControllerTest.java`. spec 의 진입점 경로.

### Tests written
새 테스트 없음 — 기존 9건의 경로·클래스 이름만 바뀌었다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
## Modification - 261211-3

### Change summary
DTO 를 **기능 1개 = 파일 1개** 로 묶었다(사용자 요청). `PostListDto` · `PostDetailDto` · `PostCreateDto` · `PostUpdateDto` 바깥 클래스 안에 각 기능의 record 를 둔다. 상세·등록·수정이 같이 쓰던 `PostDetailResponseDto` 는 `PostDetailResponseDto` · `PostCreateResponseDto` · `PostUpdateResponseDto` 로 나눴다. 목록 항목은 `PostSummaryResponseDto` → `PostListResponseDto`. 동작·응답 JSON 은 그대로다.

### Changed files
`board/dto/PostListDto.java` · `PostDetailDto.java` · `PostCreateDto.java` · `PostUpdateDto.java`(신규, 기존 DTO 파일 4개 삭제), `board/service/BoardService.java`, `board/controller/BoardController.java`, 테스트 `BoardServiceTest`(import·타입 이름).

### Tests written
새 테스트 없음 — 기존 9건의 타입 이름만 바뀌었다.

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
- **DTO 묶음 파일을 풀고 기능 폴더로 나눔**(사용자 요청 "묶지말고 그냥 풀자. 대신, 폴더를 한층 더 나누자"): `PostListDto` · `PostDetailDto` · `PostCreateDto` · `PostUpdateDto`(바깥 `final class` + private 생성자 + 안쪽 record)를 지우고, `board/dtos/postlist/` · `postdetail/` · `postcreate/` · `postupdate/` 아래에 record 를 파일 하나씩 뒀다. 폴더 이름은 Java 패키지 관례대로 소문자, 클래스 이름(`PostCreateRequestDto` 등)과 내용은 그대로라 Swagger 스키마 이름·JSON 모양은 바뀌지 않는다.
- `BoardController` · `BoardService` · `BoardServiceTest` 의 import 를 새 패키지로 바꿨다. AGENTS.md · docs(api · architecture · conventions) · README 의 DTO 규칙도 맞췄다.

### Tests written
새 테스트 없음 — 구조만 바뀌고 동작은 같다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None

## Modification - 261211-10

### Change summary
- **PK 를 32자 문자열로**(사용자 요청 "pk는 string 32자로 고정하고, uuid 생성 후 -를 뺀 32글자를 사용하도록 하자"): `PostEntity.id` 를 `Long`(bigint identity) → `String`(`varchar(32)`)으로 바꿨다. 값은 `common/entities/Uuid32` 어노테이션 + `Uuid32Generator`(Hibernate `BeforeExecutionGenerator`)가 INSERT 직전에 UUID v4 에서 `-` 를 뺀 소문자 hex 로 넣는다. 엔티티 팩토리는 id 를 정하지 않아 Spring Data `save` 가 그대로 `persist` 한다.
- 이어서 바뀐 곳: `PostJpaRepository`(`JpaRepository<PostEntity, String>`), 저장소 interface·구현의 `findById(String)`, `BoardService` 의 `userId`·`id` 인자, `BoardController` 의 `@PathVariable String id` 와 `jwt.getSubject()`(더 이상 `Long.valueOf` 안 함), 응답 DTO 의 `id`·`authorId`.
- 목록 정렬 `createdAt desc, id desc` 는 그대로 — id 가 무작위라 두 번째 기준은 이제 "같은 시각일 때 순서 고정" 용도만 한다(주석 수정).

### Tests written
새 테스트 없음 — 기존 테스트를 32자 id 기준으로 고쳤다: 없는 글 id 는 `"0".repeat(32)`(UUID v4 로는 나올 수 없는 값), 등록 테스트는 응답 `id` 가 32자 hex 인지와 `Location` 이 `/api/v1/board/<그 id>` 인지 확인. 테스트 공통 부모의 `TRUNCATE … RESTART IDENTITY` 에서 `RESTART IDENTITY` 를 뺐다(시퀀스 없음).

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐). ID 생성기는 실제 INSERT 때 동작하므로 테스트 실행으로 확인해야 한다.

### Remaining issues
- `ddl-auto: update` 는 컬럼 타입을 바꾸지 않는다. 로컬 PostgreSQL 에 예전 테이블(bigint PK)이 있으면 비우고 다시 만들어야 한다(사용자가 직접 — 예: `docker compose down -v` 후 `up -d`).

## Modification - 261211-11

### Change summary
- **DTO 를 record 에서 `public final class` 로**(사용자 요청 — record 를 풀어 쓴 클래스 모양을 보고 "이런식으로 해줘"): `PostListResponseDto` · `PostDetailResponseDto` · `PostCreateRequestDto`/`ResponseDto` · `PostUpdateRequestDto`/`ResponseDto` 6개를 `private final` 필드 · 모든 값을 받는 생성자 · 한 줄 getter 로 바꿨다. 응답 DTO 의 `from(엔티티)` 는 그대로.
- getter 이름은 record 식 `x()` 가 아니라 `getX()` — Jackson 3.1.8 은 일반 클래스에서 `x()` 를 속성으로 보지 않아 응답이 `{}` 가 된다(임시 코드로 확인). 요청 JSON 은 기본 생성자 없이 그 생성자로 만들어진다(매개변수 이름은 Spring Boot Gradle 플러그인의 `-parameters` 로 남음 — `javap` 로 `MethodParameters` 확인, 필드 1개짜리 `TokenRefreshRequestDto` 도 임시 코드로 역직렬화 확인).
- 검증·`@Schema` 어노테이션은 record 컴포넌트에서 필드로 옮겼다. JSON 키·검증 규칙·응답 모양은 바뀌지 않는다.
- 호출부를 getter 로 바꿨다: `BoardController`(`response.getId()`), `BoardService`(`request.getTitle()` · `getContent()`), `BoardServiceTest`.

### Tests written
새 테스트 없음 — 동작은 같다. 기존 테스트의 DTO 접근(`response.title()`, `PostListResponseDto::title` 등)을 `getX()` 로 바꿨다.

### Verification
`./gradlew clean compileJava compileTestJava` 성공. 테스트는 실행하지 않았다(Docker 꺼짐).

### Remaining issues
None
