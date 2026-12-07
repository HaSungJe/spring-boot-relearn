package com.example.board.member.adapter.out.security;

import com.example.board.member.application.port.out.PasswordHasher;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * PasswordHasher 포트를 BCrypt 로 구현한 어댑터.
 */
@Component
public class BCryptPasswordHasher implements PasswordHasher {

	/** BCrypt 는 입력의 앞 72바이트까지만 사용한다. 이를 넘는 입력은 Spring Security 가 예외로 거부한다. */
	private static final int BCRYPT_MAX_BYTES = 72;

	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	@Override
	public String hash(String rawPassword) {
		// 가입 요청은 @MaxUtf8Bytes(72) 로 미리 걸러지므로 여기까지 72바이트 초과 값이 오지 않는다
		return passwordEncoder.encode(rawPassword);
	}

	@Override
	public boolean matches(String rawPassword, String passwordHash) {
		// 로그인 시 72바이트를 넘는 비밀번호는 애초에 가입될 수 없으므로 "불일치"로 처리한다(500 대신 401)
		if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
			return false;
		}
		return passwordEncoder.matches(rawPassword, passwordHash);
	}
}
