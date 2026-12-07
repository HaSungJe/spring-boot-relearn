package com.example.board.member.application.port.out;

import com.example.board.member.domain.Email;
import com.example.board.member.domain.Member;
import java.util.Optional;

/**
 * 회원 조회 포트(나가는 쪽).
 * 애플리케이션은 "회원을 찾을 수 있어야 한다"는 것만 알고, JPA 인지 무엇인지는 모른다.
 */
public interface LoadMemberPort {

	Optional<Member> findById(Long id);

	Optional<Member> findByEmail(Email email);

	boolean existsByEmail(Email email);
}
