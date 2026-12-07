package com.example.board.member.adapter.in.web;

import com.example.board.common.adapter.in.web.validation.MaxUtf8Bytes;
import com.example.board.member.application.port.in.RegisterMemberCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 회원가입 요청 본문. 컨트롤러의 {@code @Valid} 가 아래 Bean Validation 제약을 검사한다.
 */
public record SignupRequest(

		@Schema(description = "이메일(로그인 ID)", example = "hong@example.com")
		@NotBlank @Email @Size(max = 100)
		String email,

		@Schema(description = "비밀번호 8~64자", example = "password1")
		@NotBlank @Size(min = 8, max = 64) @MaxUtf8Bytes(72)
		String password,

		@Schema(description = "닉네임 2~20자", example = "홍길동")
		@NotBlank @Size(min = 2, max = 20)
		String nickname) {

	public RegisterMemberCommand toCommand() {
		return new RegisterMemberCommand(email, password, nickname);
	}
}
