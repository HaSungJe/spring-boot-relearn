package com.relearn.user.dtos.tokenrefresh;

import java.time.Instant;

/** 토큰 재발급 결과 — 새 access · refresh 토큰 한 쌍 */
public final class TokenRefreshResponseDto {

    private final String accessToken;
    private final String refreshToken;
    private final String tokenType;
    private final Instant accessTokenExpiresAt;
    private final Instant refreshTokenExpiresAt;

    /** 모든 값을 받는 생성자 */
    public TokenRefreshResponseDto(String accessToken, String refreshToken, String tokenType,
            Instant accessTokenExpiresAt, Instant refreshTokenExpiresAt) {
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
