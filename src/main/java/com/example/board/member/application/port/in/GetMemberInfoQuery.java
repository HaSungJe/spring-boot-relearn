package com.example.board.member.application.port.in;

/**
 * 회원 정보 조회. 회원이 없으면 {@code BusinessException(MEMBER_NOT_FOUND)}.
 */
public interface GetMemberInfoQuery {

	MemberInfo getMemberInfo(Long memberId);
}
