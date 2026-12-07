# 03. 헥사고날 구조 (포트와 어댑터)

## 흔한 계층형 구조와의 차이

Spring 예제에서 가장 흔한 구조는 아래처럼 위에서 아래로 의존한다.

```
Controller → Service → Repository(JPA) → DB
```

이 구조에서는 서비스가 JPA 리포지토리와 JPA 엔티티를 직접 안다. 그래서 DB 기술이 바뀌면 비즈니스 로직까지 영향을 받는다.

**헥사고날 구조는 비즈니스 로직(도메인 + 유스케이스)을 가운데 두고, 바깥 기술(HTTP, DB, 암호화, JWT)을 모두 "어댑터"로 밀어낸다.** 안쪽은 바깥과 직접 연결되지 않고, 자신이 정한 **포트(인터페이스)**를 통해서만 연결된다.

아래 그림은 **코드 의존(import) 방향**만 그린 것이다. `--->`는 "사용한다(import)", `<|---`는 "구현한다(implements)"이다.

```
 adapter.in.web                application                               adapter.out
 --------------                -----------                               -----------
 AuthController   ---------->  [port.in]  RegisterMemberUseCase
 MemberController                         LoginUseCase
                                          GetMemberInfoQuery
                                                ^
                                                | implements
                               [service]  RegisterMemberService
                                          LoginService
                                          GetMemberInfoService
                                                |
                                                | uses
                                                v
                               [port.out] LoadMemberPort      <|------  MemberPersistenceAdapter  (persistence)
                                          SaveMemberPort      <|------  MemberPersistenceAdapter  (persistence)
                                          PasswordHasher      <|------  BCryptPasswordHasher      (security)
                                          TokenIssuer         <|------  JwtTokenIssuer            (security)
                                                |
                                                v
                               [domain]   Member, Email
```

- **모든 화살표가 application 쪽을 향한다.**
  - 왼쪽 web 어댑터는 `port.in`을 사용한다.
  - 오른쪽 out 어댑터는 `port.out`을 구현한다.
- application 안에서도 방향은 같다. 서비스는 `port.out` 인터페이스만 알고, 그 구현체(어댑터)의 이름은 모른다.
- **실행 흐름은 이와 반대다.** 서비스가 `loadMemberPort.findByEmail()`을 부르면 실제로는 Spring이 그 자리에 넣어둔 `MemberPersistenceAdapter`가 실행된다.
- 코드 의존 방향(어댑터 → 포트)과 실행 흐름 방향(서비스 → 어댑터)이 반대인 것, 이것을 **의존성 역전**이라 한다.

## 이 프로젝트의 패키지

```
com.example.board.member
├── domain/                         순수 자바. Spring·JPA import 없음
│   ├── Member                      회원
│   └── Email                       이메일 값 객체(소문자 정규화)
├── application/
│   ├── port/in/                    "이 앱으로 무엇을 할 수 있나"
│   │   ├── RegisterMemberUseCase, LoginUseCase, GetMemberInfoQuery
│   │   └── RegisterMemberCommand, LoginCommand, MemberInfo, LoginResult (입력·출력 record)
│   ├── port/out/                   "이 앱이 바깥에 무엇을 요구하나"
│   │   └── LoadMemberPort, SaveMemberPort, PasswordHasher, TokenIssuer, IssuedToken
│   └── service/                    유스케이스 구현
│       └── RegisterMemberService, LoginService, GetMemberInfoService
└── adapter/
    ├── in/web/                     HTTP → 유스케이스 호출
    │   └── AuthController, MemberController, SignupRequest, LoginRequest
    └── out/
        ├── persistence/            port.out 을 JPA 로 구현
        │   └── MemberJpaEntity, MemberJpaRepository, MemberPersistenceAdapter
        └── security/               port.out 을 BCrypt·JWT 로 구현
            └── BCryptPasswordHasher, JwtTokenIssuer

com.example.board.common            도메인끼리 공유하는 것
├── domain/                         BusinessException, ErrorCode, ErrorType
├── adapter/in/web/                 ErrorResponse, GlobalExceptionHandler, @CurrentMemberId, @MaxUtf8Bytes
├── adapter/out/persistence/        BaseTimeEntity (생성일·수정일)
└── config/                         SecurityConfig, JpaConfig, OpenApiConfig, WebConfig, JwtProperties
```

## 지키는 의존 규칙

| # | 규칙 | 이유 |
|---|---|---|
| 1 | `domain`은 Spring, JPA, `application`, `adapter`를 import하지 않는다 | 비즈니스 규칙이 기술에 묶이지 않게 한다 |
| 2 | `application`은 `adapter`, JPA, Spring Web·Data·Security를 import하지 않는다. `@Service`와 `@Transactional`만 허용한다 | 유스케이스가 HTTP나 DB를 모르게 한다 |
| 3 | `adapter.in`과 `adapter.out`은 서로 import하지 않는다 | 컨트롤러가 DB를 직접 건드리지 못하게 한다 |
| 4 | 어댑터는 `application.service`가 아니라 `application.port`에만 의존한다 | 구현체를 바꿔도 어댑터가 영향을 받지 않게 한다 |

> 이 규칙은 현재 코드 리뷰로 지킨다. 자동 검사(ArchUnit)는 이번 범위에서 뺐다.

## 회원가입 요청을 따라가 보기

1. `AuthController.signup()`이 `SignupRequest`를 받는다. 이때 `@Valid`로 형식을 검증한다.
2. `request.toCommand()`로 `RegisterMemberCommand`를 만들어 `RegisterMemberUseCase.register()`를 호출한다.
   - 컨트롤러는 `RegisterMemberService`라는 이름을 모른다.
3. `RegisterMemberService`가 처리한다.
   1. `new Email(...)`로 이메일을 정규화한다.
   2. `LoadMemberPort.existsByEmail()`로 중복을 검사한다.
   3. `PasswordHasher.hash()`로 비밀번호를 해시한다.
   4. `SaveMemberPort.save()`로 저장한다.
4. 포트 뒤에서는 `MemberPersistenceAdapter`(JPA)와 `BCryptPasswordHasher`가 실제로 일한다.
5. 서비스는 `MemberInfo`(비밀번호가 없는 출력 record)를 반환하고, 그대로 JSON 응답이 된다.

## 도메인 모델과 JPA 엔티티를 나눈 이유

| | `Member` (domain) | `MemberJpaEntity` (adapter.out.persistence) |
|---|---|---|
| 목적 | 비즈니스 규칙 | 테이블 매핑 |
| 어노테이션 | 없음(Lombok `@Getter`만, 컴파일 후 사라짐) | `@Entity`, `@Table`, `@Column` … |
| 이메일 | `Email` 값 객체 | `String` 컬럼 |
| 생성일·수정일 | 없음(비즈니스에 필요 없음) | `BaseTimeEntity` 상속 |

변환은 어댑터가 맡는다(`MemberJpaEntity.from(member)`, `entity.toDomain()`).

- **비용:** 클래스가 두 벌이고 변환 코드가 생긴다.
- **얻는 것:** 테이블 구조나 JPA 설정이 바뀌어도 도메인과 서비스 코드는 그대로다.

## 에러도 같은 원칙으로

- 서비스는 HTTP 상태 코드를 모른다. `BusinessException(ErrorCode.DUPLICATE_EMAIL)`처럼 **의미**만 던진다.
- `ErrorCode`는 `ErrorType.CONFLICT` 같은 종류를 가진다.
- 이것을 `409`로 바꾸는 일은 web 어댑터(`ErrorResponse.httpStatusOf`)만 한다.
- DB 예외도 마찬가지다. unique 제약 위반(SQLState `23505`)을 `DUPLICATE_EMAIL`로 바꾸는 일은 persistence 어댑터가 한다.

## 새 기능을 추가하는 순서

1. **domain:** 필요한 규칙이 있으면 도메인 객체에 메서드를 추가한다.
2. **port.in:** 유스케이스 인터페이스와 입력(command)·출력(result) record를 만든다.
3. **port.out:** 서비스가 바깥에 필요한 기능을 인터페이스로 정의한다.
4. **service:** 유스케이스를 구현한다. 서비스 테스트를 먼저 쓴다([README의 테스트 절](README.md#테스트)).
5. **adapter.out:** 포트를 JPA 등으로 구현한다.
6. **adapter.in.web:** 요청 DTO(검증 어노테이션 포함)와 컨트롤러를 만든다.
