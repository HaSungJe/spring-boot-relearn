package com.example.board.member.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.in.LoginCommand;
import com.example.board.member.application.port.in.LoginResult;
import com.example.board.member.application.port.in.LoginUseCase;
import com.example.board.member.application.port.in.RegisterMemberCommand;
import com.example.board.member.application.port.in.RegisterMemberUseCase;
import com.example.board.support.ServiceTestSupport;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * 로그인 유스케이스 테스트 (POST /api/auth/login).
 * 실제 BCrypt 비교와 실제 JWT 발급을 거치고, 발급된 토큰은 앱이 쓰는 JwtDecoder 로 다시 검증해본다.
 */
class LoginServiceTest extends ServiceTestSupport {

	@Autowired
	private LoginUseCase loginUseCase;

	@Autowired
	private RegisterMemberUseCase registerMemberUseCase;

	@Autowired
	private JwtDecoder jwtDecoder;

	private Long memberId;

	@BeforeEach
	void setUp() {
		memberId = registerMemberUseCase.register(new RegisterMemberCommand("hong@example.com", "password1", "홍길동")).id();
	}

	@Test
	void 이메일과_비밀번호가_맞으면_검증_가능한_JWT를_발급한다() {
		LoginResult result = loginUseCase.login(new LoginCommand("hong@example.com", "password1"));

		assertThat(result.tokenType()).isEqualTo("Bearer");
		assertThat(result.expiresIn()).isEqualTo(3600);

		Jwt jwt = jwtDecoder.decode(result.accessToken()); // 서명·만료가 잘못됐으면 여기서 예외
		assertThat(jwt.getSubject()).isEqualTo(String.valueOf(memberId));
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
	}

	@Test
	void 이메일은_대소문자를_구분하지_않는다() {
		LoginResult result = loginUseCase.login(new LoginCommand("HONG@Example.com", "password1"));

		assertThat(jwtDecoder.decode(result.accessToken()).getSubject()).isEqualTo(String.valueOf(memberId));
	}

	@Test
	void 비밀번호가_틀리면_INVALID_CREDENTIALS() {
		assertThatThrownBy(() -> loginUseCase.login(new LoginCommand("hong@example.com", "wrong-password")))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
	}

	@Test
	void 없는_이메일도_비밀번호_오류와_같은_INVALID_CREDENTIALS() {
		// 어떤 이메일이 가입되어 있는지 응답으로 알아낼 수 없게, 두 경우를 구분하지 않는다
		assertThatThrownBy(() -> loginUseCase.login(new LoginCommand("nobody@example.com", "password1")))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
	}

	@Test
	void BCrypt_한계인_72바이트를_넘는_비밀번호는_서버오류가_아니라_INVALID_CREDENTIALS() {
		String over72Bytes = "가".repeat(30); // 30자 = 90바이트

		assertThatThrownBy(() -> loginUseCase.login(new LoginCommand("hong@example.com", over72Bytes)))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.INVALID_CREDENTIALS);
	}
}
