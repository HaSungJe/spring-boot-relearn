package com.example.board.member.application.port.out;

/**
 * 발급된 토큰 값과 유효 시간(초).
 */
public record IssuedToken(String value, long expiresInSeconds) {
}
