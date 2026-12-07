package com.example.board.common.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 app.jwt.* 값을 담는 설정 객체.
 * 값이 잘못되면 앱이 뜨는 시점에 바로 실패하게 한다.
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration expiration) {

	/** HS256 은 256비트(32바이트) 이상의 키가 필요하다 */
	private static final int MIN_SECRET_BYTES = 32;

	public JwtProperties {
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
			throw new IllegalStateException("app.jwt.secret 은 UTF-8 기준 " + MIN_SECRET_BYTES + "바이트 이상이어야 합니다.");
		}
		if (expiration == null || expiration.isZero() || expiration.isNegative()) {
			throw new IllegalStateException("app.jwt.expiration 은 0보다 커야 합니다.");
		}
	}
}
