package com.example.board.member.adapter.in.web;

import com.example.board.member.application.port.in.LoginCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

		@Schema(example = "hong@example.com")
		@NotBlank @Email
		String email,

		@Schema(example = "password1")
		@NotBlank
		String password) {

	public LoginCommand toCommand() {
		return new LoginCommand(email, password);
	}
}
