package com.example.board.common.domain;

/**
 * 에러의 "종류". HTTP 상태 코드로의 변환은 web 어댑터({@code GlobalExceptionHandler})가 한다.
 * 도메인·애플리케이션 계층이 HTTP 를 몰라도 되도록 의미 단위로만 나눈다.
 */
public enum ErrorType {
	INVALID,
	UNAUTHENTICATED,
	FORBIDDEN,
	NOT_FOUND,
	METHOD_NOT_ALLOWED,
	UNSUPPORTED_MEDIA_TYPE,
	CONFLICT,
	INTERNAL
}
