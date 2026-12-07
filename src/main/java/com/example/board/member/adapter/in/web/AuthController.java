package com.example.board.member.adapter.in.web;

import com.example.board.member.application.port.in.LoginResult;
import com.example.board.member.application.port.in.LoginUseCase;
import com.example.board.member.application.port.in.MemberInfo;
import com.example.board.member.application.port.in.RegisterMemberUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회원가입·로그인 API (들어오는 쪽 web 어댑터).
 * 서비스 구현체가 아니라 유스케이스 인터페이스(port.in)에만 의존한다.
 */
@Tag(name = "Auth", description = "회원가입 · 로그인")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final RegisterMemberUseCase registerMemberUseCase;
	private final LoginUseCase loginUseCase;

	@Operation(summary = "회원가입")
	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public MemberInfo signup(@Valid @RequestBody SignupRequest request) {
		return registerMemberUseCase.register(request.toCommand());
	}

	@Operation(summary = "로그인",
			description = "성공하면 access token(JWT)을 발급한다. Swagger 오른쪽 위 Authorize 에 이 토큰을 넣으면 보호된 API 를 호출할 수 있다.")
	@PostMapping("/login")
	public LoginResult login(@Valid @RequestBody LoginRequest request) {
		return loginUseCase.login(request.toCommand());
	}
}
