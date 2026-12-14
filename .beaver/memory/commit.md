# commit

## 커밋 메시지 규격
- Rule: 커밋 메시지는 아래 형식 고정. 첫 줄 = 커밋 날짜 `YYYY.MM.DD`(conventional prefix 없음), 빈 줄, `- ` 불릿으로 처리 내용(기능 단위로 짧게, 기능 1개면 1줄). `Co-Authored-By:` / `🤖 Generated with` 등 트레일러·서명은 전부 넣지 않는다. 설계 근거·트레이드오프·테스트 건수는 커밋에 쓰지 않는다(`.beaver/output/` 문서가 그 자리).
  ```
  2026.12.08

  - 회원가입·로그인·토큰 재발급 API 추가
  ```
- Scope: global
- Rationale: User feedback (NestJS 프로젝트 시절 memory 에서 이관, 2026-12-08) — "기능 하나에 메세지가 너무 길어. 간결하게. 기능단위로 말하면되잖아"
- AGENTS.md application: not needed(non-code — commit process preference; ship 이 memory 를 직접 참조)
- Priority: takes precedence over AGENTS.md/defaults
