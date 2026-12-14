package com.relearn.user.dtos.login;

import java.time.Instant;

/** 로그인 결과 — access · refresh 토큰 한 쌍 */
public final class LoginResponseDto {

    private final String accessToken;
    private final String refreshToken;
    private final String tokenType;
    private final Instant accessTokenExpiresAt;
    private final Instant refreshTokenExpiresAt;

    /** 모든 값을 받는 생성자 */
    public LoginResponseDto(String accessToken, String refreshToken, String tokenType, Instant accessTokenExpiresAt,
            Instant refreshTokenExpiresAt) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
        this.accessTokenExpiresAt = accessTokenExpiresAt;
        this.refreshTokenExpiresAt = refreshTokenExpiresAt;
    }

    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public String getTokenType() { return tokenType; }
    public Instant getAccessTokenExpiresAt() { return accessTokenExpiresAt; }
    public Instant getRefreshTokenExpiresAt() { return refreshTokenExpiresAt; }
}
