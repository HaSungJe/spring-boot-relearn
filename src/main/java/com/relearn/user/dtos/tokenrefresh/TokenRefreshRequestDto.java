package com.relearn.user.dtos.tokenrefresh;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** 토큰 재발급 요청 */
public final class TokenRefreshRequestDto {

    @Schema(description = "로그인·재발급 때 받은 refresh 토큰")
    @NotBlank(message = "refresh 토큰을 입력해 주세요.")
    private final String refreshToken;

    /** 요청 JSON 도 이 생성자로 만들어진다 — Jackson 이 매개변수 이름과 JSON 키를 맞춘다 */
    public TokenRefreshRequestDto(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() { return refreshToken; }
}
