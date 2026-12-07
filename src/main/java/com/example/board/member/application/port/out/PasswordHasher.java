package com.example.board.member.application.port.out;

/**
 * 비밀번호 해시 포트. 애플리케이션은 "해시하고 비교할 수 있다"는 것만 알고, BCrypt 인지는 모른다.
 */
public interface PasswordHasher {

	String hash(String rawPassword);

	boolean matches(String rawPassword, String passwordHash);
}
