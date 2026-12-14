package com.relearn.common.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT · refresh 토큰 설정 ({@code app.jwt.*}).
 *
 * @param secret             HS256 서명 키 — UTF-8 32바이트 이상
 * @param accessTokenTtl     access 토큰 유효 시간
 * @param refreshTokenTtl    refresh 토큰 유효 시간
 * @param refreshGracePeriod 재발급 후 이전 refresh 토큰을 더 쓸 수 있는 시간
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl, Duration refreshGracePeriod) {

    private static final int MIN_SECRET_BYTES = 32;

    /** 값이 잘못되면 부팅 시점에 실패한다 */
    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret 은 UTF-8 기준 " + MIN_SECRET_BYTES + "바이트 이상이어야 합니다.");
        }
        if (accessTokenTtl == null || refreshTokenTtl == null || refreshGracePeriod == null) {
            throw new IllegalStateException("app.jwt 의 access-token-ttl, refresh-token-ttl, refresh-grace-period 는 필수입니다.");
        }
    }
}
