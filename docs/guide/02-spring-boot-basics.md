# 02. Spring Boot 기본 구조

## 진입점: `BoardApplication`

```java
@SpringBootApplication
public class BoardApplication {
	public static void main(String[] args) {
		SpringApplication.run(BoardApplication.class, args);
	}
}
```

`@SpringBootApplication`은 세 어노테이션을 합친 것이다.

| 어노테이션 | 하는 일 |
|---|---|
| `@SpringBootConfiguration` | 이 클래스도 설정 클래스(`@Configuration`)로 취급한다 |
| `@ComponentScan` | 이 클래스가 있는 패키지(`com.example.board`)와 그 하위 패키지에서 `@Component` 계열 클래스를 찾아 빈으로 등록한다 |
| `@EnableAutoConfiguration` | 클래스패스에 있는 라이브러리를 보고 필요한 설정을 자동으로 만든다 |

`SpringApplication.run`이 하는 일은 이렇다.

1. 스프링 컨테이너(ApplicationContext)를 만든다.
2. 빈을 전부 생성하고 서로 연결한다.
3. 내장 Tomcat을 8080 포트로 띄운다.

## 자동 설정 (Auto-configuration)

Spring Boot의 핵심이다. **의존성을 추가하고 설정값만 넣으면, 필요한 객체를 Boot가 알아서 만든다.** 이 프로젝트에서 실제로 일어나는 일은 아래와 같다.

| `build.gradle`에 추가한 것 | Boot가 자동으로 만드는 것 |
|---|---|
| `spring-boot-starter-webmvc` | 내장 Tomcat, `DispatcherServlet`(요청을 컨트롤러로 보내는 중앙 서블릿), JSON 변환기(Jackson 3) |
| `spring-boot-starter-data-jpa` + `postgresql` + `spring.datasource.*` 설정 | 커넥션 풀(HikariCP), `EntityManagerFactory`, 트랜잭션 매니저, Spring Data 리포지토리 구현체 |
| `spring-boot-starter-validation` | Bean Validation 검증기(Hibernate Validator) |
| `spring-boot-starter-security` | 보안 필터 체인(직접 만든 `SecurityFilterChain` 빈이 있으면 그걸 쓴다) |

직접 빈을 정의하면 자동 설정은 물러난다. 예를 들어 `SecurityConfig`에 `JwtDecoder` 빈을 만들었기 때문에, Boot는 기본 로그인 사용자(콘솔에 찍히는 임시 비밀번호)를 만들지 않는다.

## IoC 컨테이너와 빈(Bean)

**빈**은 스프링 컨테이너가 생성하고 관리하는 객체다. 개발자는 `new`로 직접 만들지 않고, 필요한 곳에 **주입(DI)** 받는다.

### 빈으로 등록하는 방법

| 방법 | 예시 (이 프로젝트) |
|---|---|
| `@Component` | `MemberPersistenceAdapter`, `BCryptPasswordHasher`, `JwtTokenIssuer` |
| `@Service` (`@Component`와 같고 의미만 다름) | `RegisterMemberService`, `LoginService` |
| `@RestController` | `AuthController`, `MemberController` |
| `@Configuration` + `@Bean` 메서드 | `SecurityConfig.jwtEncoder()`, `OpenApiConfig.openAPI()` |
| Spring Data 인터페이스 | `MemberJpaRepository`(구현체를 Spring이 런타임에 만든다) |

### 생성자 주입

```java
@Service
@RequiredArgsConstructor   // Lombok: final 필드를 받는 생성자를 만들어 준다
public class RegisterMemberService implements RegisterMemberUseCase {

	private final LoadMemberPort loadMemberPort;
	private final SaveMemberPort saveMemberPort;
	private final PasswordHasher passwordHasher;
	...
}
```

- 생성자가 하나뿐이면 `@Autowired`를 붙이지 않아도 Spring이 그 생성자로 주입한다.
- **인터페이스 타입으로 주입받는다.** `LoadMemberPort`를 구현한 빈은 `MemberPersistenceAdapter` 하나뿐이다. 그래서 Spring이 그것을 찾아 넣어준다. 서비스는 구현체 이름을 모른다. 이것이 [03 문서](03-hexagonal-architecture.md)의 헥사고날 구조가 가능한 이유다.
- 같은 인터페이스를 구현한 빈이 둘 이상이면 어느 것을 넣을지 모호해져서 시작할 때 오류가 난다. 이럴 때는 `@Qualifier`로 이름을 지정한다. `SecurityConfig` 생성자의 `@Qualifier("handlerExceptionResolver")`가 그 예다.

## 요청 하나가 처리되는 흐름

```
클라이언트
  │ HTTP
  ▼
내장 Tomcat
  ▼
Security 필터 체인 ─ 토큰 검증, 접근 권한 확인 (06 문서)
  ▼
DispatcherServlet ─ URL·메서드에 맞는 컨트롤러 메서드를 찾는다
  ▼
@RestController ─ JSON → 요청 DTO 변환, @Valid 검증 (05 문서)
  ▼
유스케이스(port.in) → 서비스 ─ @Transactional 시작
  ▼
포트(port.out) → 어댑터 ─ JPA로 DB 접근 (04 문서)
  ▼
반환값 → JSON 응답
(중간에 예외가 나면 → @RestControllerAdvice 가 에러 JSON 으로 변환)
```

## `@Transactional`

서비스 클래스에 붙인 `@Transactional`은 메서드 시작 시 트랜잭션을 열고, 정상 종료 시 커밋, `RuntimeException`이 나면 롤백한다.

- 동작 원리: Spring은 실제 서비스 객체를 감싼 **프록시**를 빈으로 등록한다. 트랜잭션 처리는 이 프록시가 한다. 그래서 같은 클래스 안에서 자기 메서드를 호출하면(`this.method()`) 프록시를 거치지 않아 트랜잭션이 적용되지 않는다.
- `@Transactional(readOnly = true)`: 조회 전용이다. Hibernate가 변경 감지를 생략해서 조금 더 가볍다. `LoginService`와 `GetMemberInfoService`에 붙였다.

## `application.yml`

앱 설정 파일이다. `src/main/resources/application.yml`에 있다.

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/board
app:
  jwt:
    secret: ${JWT_SECRET:local-dev-only-secret-change-me-0123456789}
    expiration: 1h
```

- `spring.*`은 Boot의 자동 설정이 읽는 표준 키다. VS Code에서 자동완성된다.
- `app.*`은 이 프로젝트가 직접 정한 키다. `JwtProperties` record가 `@ConfigurationProperties("app.jwt")`로 값을 받는다. `1h` 같은 문자열은 `Duration`으로 자동 변환된다.
- `${JWT_SECRET:기본값}`: 환경변수 `JWT_SECRET`이 있으면 그 값을, 없으면 `:` 뒤 기본값을 쓴다.

## `build.gradle`

```groovy
plugins {
	id 'java'
	id 'org.springframework.boot' version '4.2.0'           // bootRun, bootJar 태스크
	id 'io.spring.dependency-management' version '1.1.7'    // 의존성 버전 관리
}
```

- 의존성에 **버전을 적지 않는 이유:** Boot 4.2.0이 "서로 호환되는 버전 묶음(BOM)"을 관리한다. 그래서 `spring-boot-starter-data-jpa`처럼 이름만 적는다. springdoc처럼 Boot가 관리하지 않는 라이브러리만 버전을 적는다.
- **스타터(starter):** 기능 하나에 필요한 라이브러리 묶음이다. Boot 4부터는 기능별로 더 잘게 나뉘었다. 예: `spring-boot-starter-webmvc`, `spring-boot-starter-security-oauth2-resource-server`.
- 자주 쓰는 명령:

| 명령 | 하는 일 |
|---|---|
| `.\gradlew.bat bootRun` | 앱 실행 |
| `.\gradlew.bat test` | 테스트 실행 |
| `.\gradlew.bat build` | 컴파일 + 테스트 + 실행 가능한 jar 생성(`build/libs/`) |
| `.\gradlew.bat clean` | `build/` 삭제 |

## 디렉터리 구조

```
spring-boot-relearn/
├── build.gradle, settings.gradle   빌드 설정
├── gradlew, gradlew.bat, gradle/   Gradle Wrapper
├── compose.yaml                    로컬 PostgreSQL
├── src/main/java/com/example/board/
│   ├── BoardApplication.java       진입점
│   ├── common/                     여러 도메인이 함께 쓰는 것(에러, 설정, 공통 엔티티)
│   └── member/                     회원 도메인(가입, 로그인, 내 정보)
├── src/main/resources/
│   └── application.yml
├── src/test/java/...               테스트(main 과 같은 패키지 구조)
└── docs/guide/                     이 문서들
```

`common/`과 `member/` 안의 구조는 [03. 헥사고날 구조](03-hexagonal-architecture.md)에서 설명한다.
