# Review — main — 261214

> Pre-merge code review. Check the accumulated changes against the memory rules, AGENTS.md conventions, and the plan/spec intent.
> Location: `.beaver/output/review/` — `<stick>-review-<YYMMDD>.md` (stick = branch name with `/`→`-`, one per ship unit). For a re-review on the same day, append `-<N>`.

## Target
- stick: `main` (direct 모드 — worktree 없음) → origin: `main`
- Included features: 회원인증(`user` — 가입·로그인·토큰 재발급), 게시글(`board` — 목록·상세·등록·수정·삭제), 공통(`common` — 보안·에러·Uuid32 PK), 규약 문서(AGENTS.md · docs/)
- Change scope: 130개 파일 (추가 74 · 삭제 56). 삭제는 직전 커밋(24e02be)의 `com.example` 헥사고날 코드·`docs/guide`·`docs/superpowers` 전부, 추가는 `com.relearn` Java 47개(main 42 · test 5)와 문서·`.beaver/` 기록, 수정은 `build.gradle` · `settings.gradle` · `compose.yaml` · `application.yml` · `README.md` · `.gitignore`

## Convention Check (against AGENTS.md)
| Item | Result | Notes |
|------|------|------|
| Naming | pass | `<Module>Controller/Service`, `<대상>RepositoryInterface` / `Repository` / `JpaRepository`, `<대상>Entity`, `dtos/<기능 소문자>/<기능>RequestDto·ResponseDto`. 주석 문구 "번호" 잔재 → Finding 1 |
| Structure & layering | pass | service 는 `interfaces/` 만 주입하고 `repositories/` import 없음. controller 는 service 만 호출. 다른 모듈 데이터는 `BoardService` → `UserRepositoryInterface`. DTO 는 `final class`(private final 필드 · 생성자 · `getX()`) |
| Shared logic extraction | pass | `TokenHash`(모듈 유틸), `RepositoryErrors`·`Uuid32`(공통), `TokenProvider`(빈), `JwtProperties`(설정 record + 생성자 검증) |
| Errors & responses | pass (Low 1) | 저장소 구현의 모든 메서드 try/catch(`DataAccessException`), 쓰기는 `saveAndFlush`/`flush` + `@Transactional`, 제약 이름 분기(`uk_users_login_id` → 409). 비즈니스 실패는 service 의 `ResponseStatusException`. 삭제 204, 등록 201+Location. 회원가입 201 에 Location 없음 → Finding 2 |
| Test strength | pass (미실행) | Testcontainers 실 DB, 저장소 mock 없음, spec ✓ 행 기준. docs/testing.md "Data-Access Smoke" — 별도 smoke 없이 service 테스트가 실 DB 쿼리를 탄다(`@EntityGraph` 파생 쿼리 포함). 테스트는 한 번도 실행되지 않았다 → Finding 3 |

memory reconcile: `.beaver/memory/` 항목(대화 언어 · 커밋 메시지 규격 · 프로젝트 방향 · 동시 로그인 정책)은 모두 코드 규약이 아닌 선호·방향 결정(`불필요`)이라 AGENTS.md 이관 제안 대상 없음.

## Intended Behavior Check (against plan/spec)
- **회원인증**: 가입(아이디 중복 409 — 조회로 먼저 확인 + 동시 가입은 유니크 위반 409), 로그인(없는 아이디·틀린 비밀번호 같은 401, 72바이트 초과 비밀번호 401), 재발급(이전 refresh 는 유예 시간만, 유예 중 재발급으로 수명이 늘지 않음), 기기마다 refresh 행 1개 — spec 과 일치.
- **게시글**: 목록(정렬 무시·최신순 고정, 작성자 fetch join), 상세 404, 등록 로그인 필요 + 201/Location, 수정·삭제 본인만(403)·없는 글 404 — spec 과 일치.
- **PK**: 전 엔티티 `@Id @Uuid32 @Column(length = 32) String id`, JWT `sub` = 32자 회원 id — 사용자 결정(2026-12-11)과 일치.
- 리뷰 중 고친 것: `.beaver/output/spec-board.html`(+ `.publish.html`)이 PK 변경 전 문구("회원 번호")로 남아 있어 `spec-board.js` 로 다시 만들었다.

## Findings
| # | Severity | Location (path:line) | Description | Recommendation |
|---|--------|-----------------|------|------|
| 1 | Low | `board/interfaces/PostRepositoryInterface.java:11,14` · `board/repositories/PostRepository.java:40` · `user/interfaces/UserRepositoryInterface.java:15,18` · `user/repositories/UserRepository.java:47,53` | PK 가 32자 문자열이 된 뒤에도 Javadoc·로그 문구가 "번호로 글 찾기", "같으면 번호 내림차순", "번호가 채워진 엔티티" 로 남아 있다 | "id" 로 바꾼다 (주석·로그 문구만, 동작 무관) |
| 2 | Low | `user/UserController.java:33` | 회원가입은 201 이지만 `Location` 이 없다 — AGENTS.md "생성 201 + Location" 과 어긋난다. 다만 회원 조회 API 가 없어 가리킬 주소가 없고, spec(회원인증 가입 결과 "201, `{ id, loginId, name, birth }`")도 본문만 정했다 | 코드는 그대로 두고 AGENTS.md · docs/error-handling.md 에 "조회 API 가 없는 생성(회원가입)은 Location 없이 201" 예외를 적는다 |
| 3 | Medium | 테스트 전체 | 테스트를 한 번도 실행하지 않았다(작업 내내 Docker 꺼짐). 특히 `Uuid32Generator`(실제 INSERT 때만 동작)와 `final class` DTO 의 생성자 역직렬화는 실행으로만 최종 확인된다(역직렬화는 Jackson 3.1.8 임시 코드로 확인함) | 코드 결함은 아님 — 실행 검증은 ship 범위 밖 |

## Verdict
통과 — 동작 결함 없음. Low 2건(문구·문서)은 사용자 결정에 따라 커밋 전에 반영하거나 그대로 둔다. Medium 1건은 미실행 상태를 기록한 것이다.

### 반영 (사용자 결정: "고치고 커밋")
- Finding 1 — 주석·로그 문구 7곳의 "번호" 를 "id" 로 바꿨다(`PostRepositoryInterface`, `PostRepository`, `UserRepositoryInterface`, `UserRepository`). 동작 변화 없음.
- Finding 2 — 코드는 그대로 두고 AGENTS.md(Error & Response · Checklist)와 docs/error-handling.md 상태 코드 표에 "조회 API 가 없는 생성(회원가입)은 `Location` 없이 `201` + 본문" 예외를 적었다.
- 재확인: `./gradlew compileJava compileTestJava` 성공, `src/` 에 "번호"(비밀번호 제외) 문구 없음.
