package com.relearn.user.dtos.login;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** 로그인 요청 */
public final class LoginRequestDto {

    @Schema(description = "아이디", example = "hong123")
    @NotBlank(message = "아이디를 입력해 주세요.")
    private final String loginId;

    @Schema(description = "비밀번호", example = "password1!")
    @NotBlank(message = "비밀번호를 입력해 주세요.")
    private final String password;

    /** 요청 JSON 도 이 생성자로 만들어진다 — Jackson 이 매개변수 이름과 JSON 키를 맞춘다 */
    public LoginRequestDto(String loginId, String password) {
        this.loginId = loginId;
        this.password = password;
    }

    public String getLoginId() { return loginId; }
    public String getPassword() { return password; }
}
