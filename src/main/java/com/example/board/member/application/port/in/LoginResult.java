package com.example.board.member.application.port.in;

/**
 * 로그인 결과. 그대로 API 응답이 된다.
 *
 * @param accessToken JWT
 * @param tokenType   항상 "Bearer"
 * @param expiresIn   만료까지 남은 시간(초)
 */
public record LoginResult(String accessToken, String tokenType, long expiresIn) {
}
