package com.example.board.member.application.port.in;

/**
 * 로그인 유스케이스. 성공하면 access token 을 발급한다.
 */
public interface LoginUseCase {

	LoginResult login(LoginCommand command);
}
