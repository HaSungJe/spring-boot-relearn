# 게시판 REST API (Spring Boot 학습 프로젝트) 설계

- 작성일: 2026-12-07
- 상태: 사용자 승인됨. 이후 사용자 요청으로 헥사고날 구조(4.2절, 5.2절)를 반영함

## 1. 의도와 이유

NestJS(Node.js)로 백엔드를 해본 개발자가 Spring Boot를 익히려고 만드는 학습 프로젝트다.
주제는 회원가입, 로그인, 게시판 CRUD를 갖춘 **REST API 서버**이고 화면은 만들지 않는다.

결과물은 두 가지다.

1. **동작하는 API 서버.** 실무 표준 기술로 만든다.
2. **설명 문서.** 개발 환경 구성부터 Spring Boot 구조까지 단계별로 설명하고, 개념마다 NestJS에서 무엇에 해당하는지 나란히 적는다.

사용자가 명시한 요구:

- NestJS의 class-validator, ValidationPipe, Swagger에 해당하는 표준 기술을 반드시 포함한다.
- DB는 PostgreSQL + JPA이고 Docker로 띄운다.
- 개발 도구는 VS Code다. 설치할 확장 안내부터 시작한다.

## 2. 목표 / 비목표 / 반목표

### 목표

- VS Code로 Java/Spring을 개발할 수 있게 환경을 구성한다(확장 설치 가이드).
- Spring Boot 프로젝트 뼈대를 만들고, Docker Compose로 띄운 PostgreSQL에 JPA로 연결한다.
- 회원가입, 로그인(JWT 발급), 게시글 목록·상세·등록·수정·삭제 API를 만든다.
- 요청 검증, 전역 예외 처리(일관된 에러 JSON), Swagger UI를 갖춘다.
- 자동 테스트로 위 기능이 동작함을 확인할 수 있다.
- 단계별 설명 문서를 `docs/guide/`에 남긴다.

### 비목표 (이번 범위에서 하지 않음)

- 프론트엔드나 화면 렌더링(Thymeleaf 등)
- refresh token, 서버 측 로그아웃(토큰 무효화·블랙리스트)
- 이메일 인증, 비밀번호 찾기·변경, 회원 정보 수정·탈퇴
- 댓글, 좋아요, 첨부파일, 검색, 조회수
- 관리자 권한(Role 구분)
- DB 마이그레이션 도구(Flyway). 나중에 붙일 후속 과제로 남긴다.
- 배포, CI

### 반목표 (기능은 돌아가도 이렇게 되면 실패)

- 인터넷 튜토리얼에 흔한 **구버전 방식**을 쓰는 것. 예: `WebSecurityConfigurerAdapter` 상속, `javax.*` 패키지, Spring Boot 2/3 전용 설정. 이 프로젝트는 Spring Boot 4 기준이다.
- JWT 파싱·검증 필터를 직접 작성하는 것. 검증은 Spring Security 내장 기능에 맡긴다(4절 참고).
- JPA 엔티티를 API 응답으로 그대로 내보내는 것. 응답은 항상 DTO로 한다.
- 비밀번호를 평문으로 저장하거나, 어떤 응답에든 비밀번호(해시 포함)가 섞여 나가는 것.
- 설명 없이 "그냥 이렇게 하면 됨"으로 남는 코드. 학습이 목적이므로 핵심 설정(Security 설정, 예외 처리, JPA 관계)은 문서에서 이유까지 설명한다.

## 3. 제약 조건

- 환경: Windows 11, VS Code, Java 25 (Temurin 25.0.5.1 LTS), Docker 28. 이미 설치되어 있다.
- 시작 시점 저장소: 비어 있음(커밋 없음, `.claude/`만 있음).
- Spring Boot **4.x**. 2026-12-07 현재 Spring Initializr 기본값은 4.2.0이다.
- Swagger는 springdoc-openapi **3.x**를 쓴다. Spring Boot 4는 springdoc 3.x만 지원한다(2.x는 Boot 3용).
- Spring Boot 4는 Jackson 3(`tools.jackson` 패키지)을 쓴다. Jackson 2 기준 예제 코드와 패키지명이 다를 수 있다.

## 4. 접근 방식

### 4.1 로그인 방식

검토한 방식:

| 방식 | 내용 | 장점 | 단점 |
|---|---|---|---|
| **A. Spring Security 내장 JWT** ✅ 선택 | `oauth2-resource-server`의 JWT 지원으로 토큰을 검증하고, 로그인 API에서 `JwtEncoder`로 토큰을 발급한다 | 외부 JWT 라이브러리 없음. 직접 쓰는 보안 코드가 가장 적음. 공식 표준 | 한국어 자료가 적음. "OAuth2"라는 이름이 붙어 있어 처음엔 헷갈림(실제로 OAuth 로그인은 하지 않음) |
| B. jjwt + 커스텀 필터 | `OncePerRequestFilter`를 상속해 토큰을 직접 파싱·검증 | 국내 튜토리얼 대부분이 이 방식. 동작 원리가 코드에 다 드러남 | 보안 코드를 직접 책임져야 해서 실수 여지가 큼 |
| C. 세션(쿠키) | Spring Security 기본 세션 방식 | 서버 쪽 구성이 가장 단순하고 로그아웃이 확실함 | 프론트엔드나 앱이 따로 붙는 API 서버에서는 CORS·CSRF·쿠키 처리가 번거로움 |

**A를 선택한 이유(사용자 결정):** "표준 기술" 요구에 가장 잘 맞고, 직접 쓰는 보안 코드가 가장 적다.
B 방식에서 보이던 동작 원리, 즉 요청이 필터 체인을 지나 인증되는 흐름(NestJS Guard에 해당)은 설명 문서에서 따로 다룬다.

### 4.2 프로젝트 구조: 헥사고날 (사용자)

사용자가 헥사고날(포트와 어댑터) 구조를 요청했다. 검토한 적용 강도는 아래와 같다.

| 방식 | 내용 | 장점 | 단점 |
|---|---|---|---|
| **A. 단일 Gradle 모듈 + 순수 도메인 + ArchUnit 검사** ✅ 선택 | 패키지로 계층을 나눈다. 도메인 객체는 JPA·Spring에 의존하지 않고, JPA 엔티티는 persistence 어댑터에 따로 둔다. 의존 방향 규칙은 ArchUnit 테스트로 검사한다 | "도메인은 프레임워크를 모른다"는 핵심을 지키면서 빌드는 단순함. 규칙을 어기면 테스트가 잡아냄 | 도메인 객체와 JPA 엔티티가 중복되고 둘 사이 변환 코드가 늘어남 |
| B. Gradle 멀티 모듈 | domain / application / adapter / 실행 모듈로 분리 | 의존 방향을 컴파일러가 강제함 | 멀티 모듈 빌드 설정과 모듈 간 빈 스캔 같은, Spring 학습과 무관한 복잡도가 큼 |
| C. 실용형 | 포트와 어댑터는 나누지만 도메인 객체가 곧 JPA 엔티티 | 매퍼가 없어 코드가 적음 | 도메인이 JPA에 묶여 헥사고날의 핵심 이점을 일부 포기함 |

**A를 선택한 이유(사용자 결정):** 헥사고날의 핵심을 지키면서도 학습과 무관한 빌드 복잡도는 피할 수 있다.

## 5. 결정된 설계

> 표시 규칙: **(사용자)** = 사용자가 정함, **(제안)** = 제안했고 사용자가 이의를 달지 않음, **(빌더 재량)** = 7절 참고.

### 5.1 기술 스택

| 항목 | 선택 | NestJS 대응 |
|---|---|---|
| 언어/런타임 | Java 25 **(사용자)** | Node.js |
| 프레임워크 | Spring Boot 4.2.x **(제안)** | NestJS |
| 빌드 도구 | Gradle (Groovy DSL, Initializr 기본값) **(제안)** | npm + package.json |
| 웹 | Spring Web (Spring MVC) | @nestjs/common 컨트롤러 |
| DB | PostgreSQL (Docker Compose) **(사용자)** | 동일 |
| ORM | Spring Data JPA (Hibernate) **(사용자)** | TypeORM |
| 검증 | Jakarta Bean Validation (`spring-boot-starter-validation`) **(사용자 요구)** | class-validator |
| 검증 실행 | 컨트롤러 파라미터의 `@Valid` + `@RestControllerAdvice` **(사용자 요구)** | ValidationPipe + Exception Filter |
| API 문서 | springdoc-openapi 3.x (`starter-webmvc-ui`) **(사용자 요구)** | @nestjs/swagger |
| 인증 | Spring Security + OAuth2 Resource Server(JWT) **(사용자)** | Passport + JwtStrategy + Guard |
| 비밀번호 해시 | `BCryptPasswordEncoder` **(제안)** | bcrypt |
| 보일러플레이트 | Lombok (엔티티 위주). DTO는 Java `record` **(제안)** | — |
| 테스트 | JUnit 5. 도메인·유스케이스는 Spring 없이 단위 테스트(가짜 포트 사용), API는 Testcontainers(PostgreSQL) 통합 테스트 **(제안)** | Jest + supertest |
| 아키텍처 규칙 검사 | ArchUnit **(사용자 선택 A)** | (eslint import 규칙과 비슷한 역할) |

### 5.2 패키지 구조: 헥사고날 (사용자 선택 A)

먼저 **도메인별 패키지**로 나눈다(NestJS의 모듈 단위와 비슷하다). 각 도메인 안은 헥사고날 계층으로 나눈다.

```
com.example.board
├── BoardApplication.java          (진입점, NestJS main.ts)
├── member/                        (회원가입·로그인·내 정보)
│   ├── domain/                    Member, Email (순수 자바)
│   ├── application/
│   │   ├── port/in/               유스케이스 인터페이스 + 입력(command)/출력(result) record
│   │   ├── port/out/              LoadMemberPort, SaveMemberPort, PasswordHasher, TokenIssuer
│   │   └── service/               유스케이스 구현
│   └── adapter/
│       ├── in/web/                컨트롤러, 요청/응답 DTO
│       └── out/
│           ├── persistence/       JPA 엔티티, Spring Data 리포지토리, 포트 구현체
│           └── security/          BCrypt 해시 어댑터, JWT 발급 어댑터
├── post/                          (게시글, 같은 구조)
└── common/
    ├── domain/                    BusinessException, ErrorCode (모든 계층이 공유)
    ├── application/               PageQuery, PageResult (페이지 요청·결과, Spring Data에 의존하지 않음)
    ├── adapter/in/web/            에러 응답, 전역 예외 처리, 현재 회원 id 주입, 커스텀 검증 어노테이션
    ├── adapter/out/persistence/   생성일·수정일 공통 엔티티
    └── config/                    Security, JPA Auditing, OpenAPI 설정
```

**의존 규칙** (ArchUnit 테스트로 검사):

1. `domain`은 Spring, JPA, `application`, `adapter`에 의존하지 않는다. Lombok은 컴파일할 때만 쓰이므로 허용한다.
2. `application`은 `adapter`, JPA, Spring Web·Data·Security에 의존하지 않는다. `@Service`와 `@Transactional`만 실용적으로 허용한다.
3. `adapter.in`과 `adapter.out`은 서로 의존하지 않는다.
4. 어댑터는 서비스 구현체(`application.service`)가 아니라 포트(`application.port`)에만 의존한다.

**결정 사항:**

- **`auth` 패키지는 `member`에 합친다 (제안).** 원래 설계의 `auth`를 따로 두면 로그인 로직이 다른 도메인(member)의 포트에 의존하게 된다. API 경로(`/api/auth/**`)는 그대로 유지한다.
- **게시글은 작성자를 id로만 참조한다 (제안).** 도메인 `Post`는 `authorId`만 가진다. JPA 엔티티끼리의 `@ManyToOne` 관계(5.4절)는 persistence 어댑터 안에서만 쓴다.
- **목록·상세 조회는 읽기 전용 모델로 바로 받는다 (제안).** 목록·상세 응답에는 작성자 닉네임이 들어간다. 그래서 조회는 도메인 객체를 거치지 않고, 읽기 전용 record(`PostSummary`, `PostDetail`)로 바로 받는다(조회용 포트를 따로 둔다).

### 5.3 API 명세

모든 경로는 `/api` 아래에 둔다. 요청과 응답은 JSON이다.

| 메서드 | 경로 | 인증 | 설명 | 성공 응답 |
|---|---|---|---|---|
| POST | `/api/auth/signup` | ✗ | 회원가입 | 201, 생성된 회원 정보(id, email, nickname) |
| POST | `/api/auth/login` | ✗ | 로그인 | 200, `{ accessToken, tokenType: "Bearer", expiresIn }` |
| GET | `/api/members/me` | ✓ | 내 정보. 토큰이 동작하는지 확인하는 용도 **(제안)** | 200 |
| GET | `/api/posts?page=0&size=10` | ✗ | 게시글 목록. 최신순, 페이지 단위 | 200, 페이지 응답 |
| GET | `/api/posts/{id}` | ✗ | 게시글 상세 | 200 |
| POST | `/api/posts` | ✓ | 게시글 등록 **(사용자)** | 201 + `Location` 헤더 |
| PUT | `/api/posts/{id}` | ✓ + 작성자 본인 | 게시글 수정(제목·본문 전체 교체) | 200 |
| DELETE | `/api/posts/{id}` | ✓ + 작성자 본인 **(사용자)** | 게시글 삭제 | 204 |

- **수정도 작성자 본인만** 할 수 있다 **(제안)**. 원래 요구는 "로그인 필요"뿐이었지만, 그대로면 로그인한 누구나 남의 글을 고칠 수 있어서 삭제와 같은 규칙을 제안했다.
- 목록 항목에는 id, 제목, 작성자 닉네임, 작성일이 들어간다. 상세에는 본문과 수정일이 추가된다.
- 페이지 응답 형식(Spring Data의 `Page`를 그대로 직렬화할지, 별도 DTO로 감쌀지)은 빌더 재량이다. 다만 클라이언트에 필요한 정보(항목 목록, 현재 페이지, 크기, 전체 개수, 전체 페이지 수)는 반드시 들어가야 한다.

### 5.4 데이터 모델

**members**

| 컬럼 | 타입 | 제약 |
|---|---|---|
| id | bigint | PK, 자동 증가 |
| email | varchar | NOT NULL, UNIQUE. 로그인 ID |
| password | varchar | NOT NULL, BCrypt 해시 |
| nickname | varchar | NOT NULL |
| created_at / updated_at | timestamp | JPA Auditing으로 자동 기록 |

**posts**

| 컬럼 | 타입 | 제약 |
|---|---|---|
| id | bigint | PK, 자동 증가 |
| title | varchar(100) | NOT NULL |
| content | text | NOT NULL |
| member_id | bigint | FK → members.id, NOT NULL |
| created_at / updated_at | timestamp | JPA Auditing |

- 관계: Post N : 1 Member (`@ManyToOne`, 지연 로딩).
- 스키마는 개발 중 `spring.jpa.hibernate.ddl-auto: update`로 자동 생성한다 **(제안)**. TypeORM `synchronize: true`와 같은 개념이고, 운영 환경용 마이그레이션은 비목표다.
- 게시글을 삭제하면 행을 실제로 지운다. soft delete는 하지 않는다 **(제안)**.

### 5.5 입력 검증 규칙 (제안)

| 필드 | 규칙 |
|---|---|
| email | 필수, 이메일 형식, 최대 100자. 앞뒤 공백을 없애고 소문자로 바꾼 뒤 저장·비교한다(대소문자만 다른 이메일로 중복 가입하는 것을 막음) |
| password | 필수, 8~64자. 추가로 UTF-8 기준 72바이트 이하여야 한다. BCrypt는 72바이트까지만 처리하므로, 넘으면 500이 아니라 400으로 응답한다 |
| nickname | 필수, 2~20자 |
| title | 필수(공백만으로는 불가), 최대 100자 |
| content | 필수(공백만으로는 불가) |

### 5.6 에러 응답

모든 에러는 같은 JSON 형식으로 돌려준다.

```json
{
  "status": 400,
  "code": "INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다.",
  "errors": [ { "field": "email", "message": "이메일 형식이 아닙니다." } ]
}
```

| 상황 | HTTP | 비고 |
|---|---|---|
| 검증 실패 | 400 | `errors`에 필드별 사유 |
| 토큰 없음·만료·위조 | 401 | Security 계층에서도 위 JSON 형식으로 응답(기본 빈 응답 대신) |
| 로그인 실패 | 401 | 이메일이 없는 경우와 비밀번호가 틀린 경우를 구분하지 않는 같은 메시지 |
| 작성자가 아닌 사람의 수정·삭제 | 403 | |
| 없는 게시글 | 404 | |
| 이메일 중복 가입 | 409 | |
| 그 밖의 예외 | 500 | 내부 정보(스택트레이스 등)는 노출하지 않음 |

`code` 값의 이름 체계는 빌더 재량이다.

### 5.7 인증·인가 흐름 (방식 A)

- **로그인:** 이메일로 회원을 찾고 BCrypt로 비밀번호를 비교한다. 맞으면 `JwtEncoder`로 access token을 발급한다.
  - 서명 알고리즘: HS256(대칭키). 비밀키는 설정 파일에서 읽고, 환경변수로 덮어쓸 수 있게 한다. 개발용 기본값은 둔다.
  - 토큰 내용: `sub` = 회원 id. 필요하면 email·nickname 클레임도 넣는다. 만료는 1시간 **(제안)**.
- **검증:** Spring Security Resource Server가 `Authorization: Bearer <token>` 헤더를 검증한다. 같은 비밀키로 만든 `JwtDecoder`를 쓴다.
- **현재 사용자 꺼내기:** 커스텀 어노테이션 `@CurrentMemberId Long memberId`를 만들어 컨트롤러 파라미터로 현재 회원 id를 받는다. 내부에서는 `HandlerMethodArgumentResolver`가 JWT의 `sub` 값을 꺼낸다. NestJS의 커스텀 `@User()` 데코레이터에 해당한다.
- **헥사고날 관점:** 비밀번호 해시(`PasswordHasher`)와 토큰 발급(`TokenIssuer`)은 application의 out 포트로 정의한다. BCrypt와 `JwtEncoder`는 그 포트를 구현한 어댑터일 뿐이다. 토큰 검증(필터 체인)은 들어오는 쪽 인프라라서 `common/config`에서 설정한다.
- **URL 규칙** (`SecurityFilterChain` 빈):
  - 허용: `POST /api/auth/**`, `GET /api/posts/**`, Swagger 경로(`/swagger-ui/**`, `/v3/api-docs/**`)
  - 그 외 모든 요청: 인증 필요
  - 세션을 만들지 않는다(STATELESS). CSRF는 끈다. 쿠키를 쓰지 않는 토큰 방식 API이기 때문이다.
- **작성자 확인:** 서비스 계층에서 게시글 작성자 id와 현재 회원 id를 비교하고, 다르면 403 예외를 던진다.
- **Swagger:** Bearer 인증 스킴을 등록해 Swagger UI의 "Authorize" 버튼으로 토큰을 넣고 보호된 API를 바로 호출해볼 수 있게 한다.

### 5.8 로컬 실행 환경

- 저장소 루트의 `compose.yaml`로 PostgreSQL 컨테이너를 띄운다(`docker compose up -d`).
  - 데이터는 named volume에 보관해 컨테이너를 재시작해도 남게 한다.
  - DB 이름, 사용자, 비밀번호는 개발용 값으로 하고 `application.yml`과 맞춘다.
- Spring Boot의 Docker Compose 자동 실행 기능(`spring-boot-docker-compose`)은 쓰지 않는다 **(제안)**. 학습 단계에서는 DB를 직접 띄우고 연결 설정을 `application.yml`에 명시적으로 적는 편이 흐름을 이해하기 쉽다.
- 설정 파일은 `application.yml` 하나로 시작한다. 프로필 분리는 하지 않는다. 테스트는 Testcontainers가 DB를 따로 띄운다.

### 5.9 테스트

> **2026-12-07 사용자 지시로 변경:** 테스트는 **API별 service 단 테스트만** 작성한다. 목적은 비즈니스 로직 검증이다.
> 가짜 포트는 쓰지 않는다. 실제 Spring 빈(JPA 어댑터 + Testcontainers PostgreSQL, BCrypt, JWT)으로 서비스를 호출해서 검증한다.
> 아키텍처 테스트(ArchUnit)와 HTTP 단의 API 테스트(MockMvc)는 만들지 않는다. API 동작은 앱을 띄우고 HTTP 요청을 보내 직접 확인한다.
> 아래 원래 내용은 기록으로 남겨둔다.

- **단위 테스트:** 도메인 객체와 유스케이스 서비스를 Spring 없이 테스트한다. 포트는 손으로 만든 가짜 구현(in-memory)으로 바꿔 끼운다. 헥사고날 구조가 테스트를 어떻게 쉽게 만드는지 보여주는 것도 목적이다.
- **아키텍처 테스트:** ArchUnit으로 5.2절의 의존 규칙을 검사한다.
- **통합 테스트:** 기능별로 작성한다. 앱 전체를 띄우고 Testcontainers PostgreSQL을 붙인 뒤 HTTP 요청으로 검증한다.
- 최소한 확인할 시나리오:
  - 가입 성공, 이메일 중복(409), 검증 실패(400)
  - 로그인 성공(토큰 발급), 로그인 실패(401)
  - 토큰 없이 보호 API 호출(401), 잘못된 토큰(401)
  - 게시글 등록·목록(페이지)·상세·수정·삭제 성공
  - 남의 글 수정·삭제(403), 없는 글(404)
- 테스트를 실행하려면 Docker가 켜져 있어야 한다. 설명 문서에도 적는다.

### 5.10 설명 문서 (`docs/guide/`, 한국어)

> **2026-12-07 사용자 지시로 변경:** 코드 주석과 설명 문서에 NestJS(및 TypeORM, class-validator 등 Node 생태계) 비교를 넣지 않는다. Spring Boot 기준으로만 설명한다. 아래 "NestJS 대응" 문구는 적용하지 않는다.

진행 순서에 맞춰 나눈다. 파일명과 세부 구성은 빌더 재량이다.

1. **VS Code 환경 구성:** 설치할 확장과 각 확장의 역할(Extension Pack for Java, Spring Boot Extension Pack 등), JDK 인식 확인, 프로젝트 생성 방법.
2. **Spring Boot 구조:** IoC/DI와 빈, 계층 구조(Controller-Service-Repository), 진입점과 자동 설정, `application.yml`. 개념마다 NestJS 대응을 적는다(Module/Provider/Controller ↔ 패키지·@Component/@Service/@RestController 등).
3. **헥사고날 구조:** 흔한 Spring 계층형 구조와 무엇이 다른지, port in/out과 adapter in/out의 역할, 의존 방향 규칙과 ArchUnit 검사. NestJS의 "인터페이스 + 주입 토큰" 패턴과 비교한다.
4. **DB 연결:** Docker Compose, datasource 설정, JPA 엔티티와 Repository, 연관관계, 트랜잭션. TypeORM과 비교한다.
5. **검증·예외·Swagger:** Bean Validation ↔ class-validator, `@Valid` ↔ ValidationPipe, `@RestControllerAdvice` ↔ Exception Filter, springdoc ↔ @nestjs/swagger.
6. **Security와 JWT:** 필터 체인이 요청을 처리하는 흐름(NestJS Guard와 비교), 토큰 발급과 검증, 작성자 확인.
7. **실행과 테스트:** 실행 방법, Swagger로 직접 호출해보기, 테스트 실행 방법.

## 6. 진행 방식 (사용자)

사용자가 각 단계를 따라가며 배우는 것이 목적이다. 그래서 한 번에 다 만들지 않고 단계별로 나눈다.

- **빌더가 구현하고, 단계마다 멈춘다.** 한 단계가 끝나면 아래 세 가지를 내놓고 멈춘다. 사용자가 확인하면 다음 단계로 넘어간다.
  1. 그 단계의 코드
  2. 그 단계의 설명 문서. 사용자가 직접 따라 치는 튜토리얼이 아니라, 완성된 코드를 설명하면서 핵심 부분을 인용하는 형식이다.
  3. 사용자가 직접 실행해볼 것. 명령어, 확인할 화면이나 응답을 적는다.
- 각 단계가 끝날 때마다 앱이 실행 가능한 상태여야 한다.
- **VS Code 확장은 사용자가 직접 설치한다.** 빌더는 설치 명령어를 가이드에 적어 안내한다.
- **커밋은 사용자가 요청할 때만 한다.** 단계별 커밋은 제안했지만 사용자가 답하지 않았으므로 기본으로 하지 않는다.
- 권장 순서: 환경·뼈대 → DB 연결 → 회원가입(검증·예외·Swagger) → 로그인(JWT) → 게시글 CRUD.

## 7. 빌더 재량

- 의존성의 정확한 버전(Spring Boot 4.2.x 패치, springdoc 3.x 패치, Testcontainers 등)과 Gradle Wrapper 버전
- PostgreSQL 이미지 태그. 현재 안정 메이저 버전을 쓴다.
- 기본 패키지명, 클래스·파일 이름, 에러 `code` 이름 체계
- 페이지 응답 DTO의 정확한 형태(5.3의 필수 정보는 포함)
- 테스트 도구의 세부 선택(MockMvc / RestTestClient / TestRestTemplate 등)
- Lombok 사용 범위의 세부 사항
- 설명 문서의 파일 분할과 분량
