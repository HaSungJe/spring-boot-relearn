package com.example.board.member.application.port.in;

/**
 * 회원가입 유스케이스(들어오는 쪽 포트). 컨트롤러는 이 인터페이스에만 의존한다.
 */
public interface RegisterMemberUseCase {

	MemberInfo register(RegisterMemberCommand command);
}
