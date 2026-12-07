package com.example.board.member.application.port.out;

import com.example.board.member.domain.Member;

/**
 * 회원 저장 포트(나가는 쪽).
 * 구현체는 이메일 중복(unique 제약 위반)을 {@code BusinessException(DUPLICATE_EMAIL)} 로 바꿔 던져야 한다.
 */
public interface SaveMemberPort {

	Member save(Member member);
}
