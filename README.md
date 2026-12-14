# relearn

회원 인증과 게시판을 갖춘 **Spring Boot REST API 서버**.
규약은 [AGENTS.md](AGENTS.md), 주제별 상세는 [docs/](docs/) 참고.

## 기술 스택

| 영역 | 사용 |
|---|---|
| 언어 · 빌드 | Java 25, Gradle (Wrapper 9.9.3) |
| 프레임워크 | Spring Boot 4.2 (Spring Web MVC) |
| DB | PostgreSQL 18 (Docker Compose) + Spring Data JPA (Hibernate) |
| 인증 | Spring Security + OAuth2 Resource Server (JWT, HS256), BCrypt |
| 입력 검증 | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| API 문서 | springdoc-openapi 3 (Swagger UI) |
| 테스트 | JUnit 5, AssertJ, MockMvcTester, Testcontainers |

## 실행

필요한 것: JDK 25, Docker Desktop.

1. DB 띄우기

   ```powershell
   docker compose up -d
   ```

2. 서버 실행 (기본 포트 8080)

   ```powershell
   .\gradlew.bat bootRun
   ```

3. Swagger UI: <http://localhost:8080/swagger-ui.html>
   로그인 응답의 `accessToken` 을 오른쪽 위 **Authorize** 에 넣으면 보호된 API 를 호출할 수 있다.

설정 기본값은 [application.yml](src/main/resources/application.yml)에 있고, 환경변수로 덮어쓴다([.env.example](.env.example)): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`. 테이블은 엔티티를 보고 자동으로 만든다(`ddl-auto: update`).

DB 중지는 `docker compose down`, 데이터까지 지우려면 `docker compose down -v`.

## API

모든 경로는 `/api/v1` 아래, 요청·응답은 JSON(camelCase).

| 메서드 | 경로 | 인증 | 설명 | 성공 |
|---|---|---|---|---|
| POST | `/user/signup` | | 회원가입 (`loginId`, `password`, `name`, `birth`) | 201 |
| POST | `/user/login` | | 로그인 → access · refresh 토큰 | 200 |
| POST | `/user/refresh` | | 토큰 재발급 (`refreshToken`) | 200 |
| GET | `/board?page=0&size=10` | | 게시글 목록 (최신순, 페이지 0부터, 최대 100개) | 200 |
| GET | `/board/{id}` | | 게시글 상세 | 200 |
| POST | `/board` | ✓ | 게시글 등록 | 201 + `Location` |
| PUT | `/board/{id}` | ✓ 본인 | 게시글 수정 (제목·본문 전체 교체) | 200 |
| DELETE | `/board/{id}` | ✓ 본인 | 게시글 삭제 | 204 |

### 토큰

- **access**: JWT, 20분. `Authorization: Bearer <accessToken>` 으로 보낸다. 서버는 서명·만료만 검사한다.
- **refresh**: 무작위 문자열, 365일. DB 에는 해시만 저장한다. 로그인할 때마다(기기마다) 따로 생긴다.
- **재발급**: refresh 를 보내면 새 access · refresh 한 쌍을 준다. 이전 refresh 는 1분 동안만 더 쓸 수 있다.

### 에러 응답

모든 에러는 ProblemDetail(RFC 9457) 형식이다. 입력 검증 실패는 `errors` 에 필드별 사유가 붙는다.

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

| 상태 | 언제 |
|---|---|
| 400 | 입력 검증 실패, JSON 형식 오류 |
| 401 | 토큰 없음·만료·위조, 로그인 실패, refresh 무효 |
| 403 | 남의 글 수정·삭제 |
| 404 | 없는 게시글 |
| 409 | 아이디 중복 |

## 테스트

Docker Desktop 이 켜져 있어야 한다(Testcontainers 가 테스트용 PostgreSQL 을 따로 띄운다 — 개발 DB 는 건드리지 않는다).

```powershell
.\gradlew.bat test
```

```powershell
.\gradlew.bat test --tests "*BoardServiceTest*"
```

## 구조

**모듈 → 계층** 순서로 나눈다. 모듈은 기능 단위로 묶은 패키지(`user`, `board`)다. 모듈마다 controller·service 는 1개씩이라 모듈 바로 아래 두고, 여러 개가 되는 것은 하위 패키지로 둔다.

```
src/main/java/com/relearn/
├── RelearnApplication.java
├── user/      회원 모듈 — 가입 · 로그인 · 토큰 재발급
│   ├── UserController.java · UserService.java
│   └── interfaces/ · repositories/ · entities/ · security/ · dtos/
├── board/     게시판 모듈 — 게시글 CRUD
│   ├── BoardController.java · BoardService.java
│   └── interfaces/ · repositories/ · entities/ · dtos/
└── common/    공통 — config(Security · JPA · OpenAPI · JWT 설정) · exception · entities · validation
```

DTO 는 기능마다 `dtos/` 아래 소문자 폴더(`signup/`, `postcreate/` …)를 두고, 그 안에 `<기능>RequestDto.java` · `<기능>ResponseDto.java` 를 파일 하나씩 둔다.

DB 접근은 **interface + 구현 세트**(헥사고날의 포트·어댑터)로 나눈다. 서비스는 `interfaces/` 의 저장소 interface 에만 의존하고, 구현과 Spring Data 는 `repositories/` 안에 있다. 주고받는 값은 엔티티다. DB 오류는 저장소 구현이 try/catch 로 HTTP 오류로 바꾸고, 비즈니스 판단(없음·본인 확인 등)과 그 오류는 서비스가 맡는다.

```
Controller → Service → <대상>RepositoryInterface ← <대상>Repository → <대상>JpaRepository → DB
```

자세한 규칙은 [docs/architecture.md](docs/architecture.md), [docs/data-layer.md](docs/data-layer.md).
