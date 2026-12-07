package com.example.board.member.application.port.in;

import com.example.board.member.domain.Member;

/**
 * 회원 정보 출력 모델. 비밀번호(해시)는 담지 않는다. 그대로 API 응답으로 쓰인다.
 */
public record MemberInfo(Long id, String email, String nickname) {

	public static MemberInfo from(Member member) {
		return new MemberInfo(member.getId(), member.getEmail().value(), member.getNickname());
	}
}
