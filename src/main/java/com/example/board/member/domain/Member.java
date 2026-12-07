package com.example.board.member.domain;

import java.util.Objects;
import lombok.Getter;

/**
 * 회원 도메인 모델.
 * 순수 자바 객체다. JPA·Spring 어노테이션이 없다(DB 매핑은 adapter.out.persistence.MemberJpaEntity 가 담당).
 */
@Getter
public class Member {

	private final Long id;
	private final Email email;
	private final String passwordHash;
	private final String nickname;

	private Member(Long id, Email email, String passwordHash, String nickname) {
		this.id = id;
		this.email = Objects.requireNonNull(email);
		this.passwordHash = Objects.requireNonNull(passwordHash);
		this.nickname = Objects.requireNonNull(nickname);
	}

	/** 새로 가입하는 회원. 아직 저장 전이라 id 가 없다. */
	public static Member register(Email email, String passwordHash, String nickname) {
		return new Member(null, email, passwordHash, nickname);
	}

	/** 이미 저장된 회원을 다시 만들 때(DB 에서 읽어올 때) 쓴다. */
	public static Member of(Long id, Email email, String passwordHash, String nickname) {
		return new Member(id, email, passwordHash, nickname);
	}
}
