package com.example.board.member.application.service;

import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import com.example.board.member.application.port.in.LoginCommand;
import com.example.board.member.application.port.in.LoginResult;
import com.example.board.member.application.port.in.LoginUseCase;
import com.example.board.member.application.port.out.LoadMemberPort;
import com.example.board.member.application.port.out.PasswordHasher;
import com.example.board.member.application.port.out.IssuedToken;
import com.example.board.member.application.port.out.TokenIssuer;
import com.example.board.member.domain.Email;
import com.example.board.member.domain.Member;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로그인 유스케이스 구현.
 * 이메일이 없는 경우와 비밀번호가 틀린 경우를 같은 에러(INVALID_CREDENTIALS)로 처리한다.
 * 그래야 응답만 보고 어떤 이메일이 가입되어 있는지 알아낼 수 없다.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class LoginService implements LoginUseCase {

	private static final String TOKEN_TYPE = "Bearer";

	private final LoadMemberPort loadMemberPort;
	private final PasswordHasher passwordHasher;
	private final TokenIssuer tokenIssuer;

	@Override
	public LoginResult login(LoginCommand command) {
		Member member = loadMemberPort.findByEmail(new Email(command.email()))
			.filter(found -> passwordHasher.matches(command.rawPassword(), found.getPasswordHash()))
			.orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

		IssuedToken token = tokenIssuer.issue(member.getId());
		return new LoginResult(token.value(), TOKEN_TYPE, token.expiresInSeconds());
	}
}
