package com.example.board.member.application.port.out;

/**
 * 토큰 발급 포트. 애플리케이션은 "회원 id 로 토큰을 만들 수 있다"는 것만 알고, JWT 인지는 모른다.
 */
public interface TokenIssuer {

	IssuedToken issue(Long memberId);
}
