# project-direction

## 프로젝트 범위와 출발점
- Rule: 이 저장소는 NestJS 백엔드를 버리고 Spring Boot 4 + Java 25 로 새로 만든 프로젝트다. 기능은 회원가입(이름·생년월일·아이디·비밀번호)·로그인·JWT 재발급과 게시글 CRUD 만. Redis 를 연결하지 않고, SNS 로그인을 하지 않는다. 직전 커밋(24e02be)의 Spring 코드는 버렸다 — 되살리지 않는다. 목적은 사용자가 보기 편한 형태로 Spring Boot 를 시작하는 것이다. 기술은 Spring 표준(Security 내장 JWT, Spring Data JPA, Bean Validation, ProblemDetail)을 쓰되, 코드 모양(폴더·이름)은 사용자가 익숙한 형태를 따른다 — 구체 규칙은 AGENTS.md 가 단일 원천이다(모듈→계층, 복수형 폴더, Dto/Entity 접미사, DB 접근은 interface+구현 세트로 엔티티를 그대로 주고받음 — 순수 객체(models) 없음, 판단은 service, DB 오류는 저장소 구현 try/catch, DTO 는 `dtos/<기능 소문자>/` 폴더에 `final class` 1개 = 파일 1개(필드·생성자·`getX()` 가 보이게 — record 아님), PK 는 UUID v4 에서 `-` 를 뺀 32자 문자열). DDD 식 "행위를 가진 모델"은 쓰지 않는다.
- Scope: global
- Rationale: User feedback 2026-12-07 — "회원가입은 이름/생년월일/아이디/비밀번호 입력 후 간단 가입. sns말고", "redis 연결 안함", "커밋된 spring코드를 버리려고", "spring-boot를 내가 보기 편한 형태로 구성해서 시작해보려는게 목적", 방식 1(Spring 표준) 선택. 2026-12-11 변경 — 폴더·이름을 사용자 형태로 잇달아 바꾸고("계층형으로", "Dto 붙이는게 낫지않나", "repositories/dtos/entities"), "헥사고날기법을 추가하자 … interface와 세트로" 로 DB 접근을 포트·어댑터로 바꿈. 이어서 "models 폴더는 왜 있어? … service단에서 체크 가능한 기능 아님? DDD의 잔재야?" → models 제거(B안), "error를 service에서 만드는게 맞아? repository쪽에서 … try/catch 걸어서" → DB 오류는 저장소 구현에서. DTO 묶음 파일(`final class` + private 생성자)에 대해 "묶지말고 그냥 풀자. 대신, 폴더를 한층 더 나누자" → 기능별 소문자 폴더 + 파일 분리. "pk는 string 32자로 고정하고, uuid 생성 후 -를 뺀 32글자를 사용하도록 하자" → 모든 PK 를 bigint identity 에서 32자 문자열로. record 를 풀어 쓴 클래스 모양(필드·생성자·접근자)을 보고 "이런식으로 해줘" → DTO 를 record 에서 `public final class` 로(접근자는 Jackson 이 읽는 `getX()`). "NestJS 모양을 흉내 내지 않음" 문구는 이 결정들과 맞지 않아 뺐다.
- AGENTS.md application: not needed(non-code — project direction)
- Priority: takes precedence over AGENTS.md/defaults

## 동시 로그인은 기기마다 유지
- Rule: 같은 계정이 다른 기기에서 로그인해도 기존 기기 로그인을 끊지 않는다. access 토큰은 서명·만료만 검사(요청마다 DB 조회 없음) — refresh 를 끊어도 받은 access 는 만료까지 유효한 것을 수용.
- Scope: auth
- Rationale: User feedback 2026-12-07 — "기기마다 유지 (추천)" 선택
- AGENTS.md application: not needed(non-code — product policy)
- Priority: takes precedence over AGENTS.md/defaults
