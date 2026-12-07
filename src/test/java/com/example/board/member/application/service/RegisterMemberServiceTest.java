package com.example.board.member.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.in.MemberInfo;
import com.example.board.member.application.port.in.RegisterMemberCommand;
import com.example.board.member.application.port.in.RegisterMemberUseCase;
import com.example.board.member.application.port.out.LoadMemberPort;
import com.example.board.member.application.port.out.PasswordHasher;
import com.example.board.member.domain.Member;
import com.example.board.member.adapter.out.persistence.MemberJpaRepository;
import com.example.board.support.ServiceTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * 회원가입 유스케이스 테스트 (POST /api/auth/signup).
 * 실제 서비스 빈 + 실제 JPA 저장(PostgreSQL) + 실제 BCrypt 를 사용한다.
 */
class RegisterMemberServiceTest extends ServiceTestSupport {

	@Autowired
	private RegisterMemberUseCase registerMemberUseCase;

	@Autowired
	private LoadMemberPort loadMemberPort;

	@Autowired
	private PasswordHasher passwordHasher;

	@Autowired
	private MemberJpaRepository memberJpaRepository;

	@Test
	void 가입하면_회원정보를_반환하고_이메일은_소문자로_정규화된다() {
		MemberInfo info = registerMemberUseCase.register(new RegisterMemberCommand("Hong@Example.com", "password1", "홍길동"));

		assertThat(info.id()).isNotNull();
		assertThat(info.email()).isEqualTo("hong@example.com");
		assertThat(info.nickname()).isEqualTo("홍길동");
	}

	@Test
	void 비밀번호는_BCrypt_해시로_저장되고_원래_비밀번호와_매칭된다() {
		MemberInfo info = registerMemberUseCase.register(new RegisterMemberCommand("hong@example.com", "password1", "홍길동"));

		String storedHash = loadMemberPort.findById(info.id()).map(Member::getPasswordHash).orElseThrow();
		assertThat(storedHash).isNotEqualTo("password1").startsWith("$2");
		assertThat(passwordHasher.matches("password1", storedHash)).isTrue();
	}

	@Test
	void 대소문자만_다른_이메일로_다시_가입하면_DUPLICATE_EMAIL() {
		registerMemberUseCase.register(new RegisterMemberCommand("hong@example.com", "password1", "홍길동"));

		assertThatThrownBy(
				() -> registerMemberUseCase.register(new RegisterMemberCommand("HONG@example.com", "password2", "다른닉네임")))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(ErrorCode.DUPLICATE_EMAIL);
		assertThat(memberJpaRepository.count()).isEqualTo(1);
	}
}
