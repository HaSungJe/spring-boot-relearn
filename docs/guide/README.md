# 게시판 API 가이드

Spring Boot 4.2 + Java 25로 만든 게시판 REST API다. 현재 회원가입·로그인까지 구현되어 있고, 게시글 CRUD는 다음 단계에서 만든다.

## 문서 목차

| 문서 | 내용 |
|---|---|
| [01. VS Code 개발 환경](01-vscode-setup.md) | 설치할 확장, 실행·디버그 방법, 프로젝트 생성 방법 |
| [02. Spring Boot 기본 구조](02-spring-boot-basics.md) | 진입점, 자동 설정, 빈과 DI, 요청 흐름, `@Transactional`, 설정 파일, Gradle |
| [03. 헥사고날 구조](03-hexagonal-architecture.md) | 포트와 어댑터, 패키지 구성, 의존 규칙, 요청 따라가기 |
| [04. PostgreSQL + JPA](04-database-jpa.md) | Docker Compose, datasource, 엔티티, 리포지토리, 예외 변환 |
| [05. 검증 · 에러 · Swagger](05-validation-error-swagger.md) | Bean Validation, 커스텀 제약, 전역 예외 처리, springdoc |
| [06. Security + JWT](06-security-jwt.md) | 필터 체인, 토큰 발급·검증, 401/403 처리, `@CurrentMemberId` |

## 실행

```powershell
docker compose up -d
```

```powershell
.\gradlew.bat bootRun
```

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- 종료: 실행 중인 터미널에서 `Ctrl+C`. DB까지 끄려면 `docker compose down`.

## API

| 메서드 | 경로 | 인증 | 설명 |
|---|---|---|---|
| POST | `/api/auth/signup` | | 회원가입 → 201 `{id, email, nickname}` |
| POST | `/api/auth/login` | | 로그인 → 200 `{accessToken, tokenType, expiresIn}` |
| GET | `/api/members/me` | Bearer | 내 정보 |

에러 형식과 코드는 [05 문서](05-validation-error-swagger.md#에러-응답-형식)를 본다.

## 테스트

```powershell
.\gradlew.bat test
```

**테스트를 실행하려면 Docker Desktop이 켜져 있어야 한다.**

- **무엇을 테스트하나:** API별 **서비스(유스케이스)** 를 테스트한다. 비즈니스 로직을 검증하는 것이 목적이다.
  - `RegisterMemberServiceTest`: 가입, 이메일 정규화, BCrypt 저장, 중복 가입
  - `LoginServiceTest`: 토큰 발급과 검증, 대소문자 무시, 틀린 비밀번호, 없는 이메일, 72바이트 초과
  - `GetMemberInfoServiceTest`: 조회, 없는 회원
- **가짜 객체를 쓰지 않는다.** `ServiceTestSupport`가 `@SpringBootTest`로 실제 Spring 컨텍스트를 띄운다. 그래서 실제 JPA 어댑터, BCrypt, `JwtEncoder`/`JwtDecoder` 빈이 그대로 동작한다.
- **테스트 전용 DB:** `TestcontainersConfiguration`이 테스트 시작 시 Docker로 PostgreSQL 컨테이너(`postgres:19-alpine`)를 새로 띄운다. `@ServiceConnection`이 datasource 설정을 그 컨테이너로 바꿔준다. 그래서 개발용 DB(`compose.yaml`)의 데이터는 건드리지 않는다. 테스트가 끝나면 컨테이너는 사라진다.
- **테스트 간 격리:** 매 테스트 전에 `TRUNCATE TABLE members RESTART IDENTITY CASCADE`로 테이블을 비운다.
- **컨텍스트 공유:** 모든 서비스 테스트가 같은 부모 클래스(`ServiceTestSupport`)를 쓴다. 그래서 Spring 컨텍스트와 컨테이너는 한 번만 뜨고 여러 테스트 클래스가 재사용한다.
- VS Code의 **Testing** 패널에서 테스트 하나씩 실행하거나 디버그할 수도 있다.
