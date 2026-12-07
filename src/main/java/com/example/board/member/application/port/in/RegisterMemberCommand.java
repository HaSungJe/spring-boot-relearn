package com.example.board.member.application.port.in;

/**
 * 회원가입 입력값. 형식 검증(@Email 등)은 web 어댑터의 요청 DTO 에서 이미 끝난 상태로 들어온다.
 */
public record RegisterMemberCommand(String email, String rawPassword, String nickname) {
}
