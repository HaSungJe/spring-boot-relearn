package com.example.board.common.domain;

/**
 * 비즈니스 규칙 위반을 나타내는 예외.
 * 도메인·애플리케이션 계층은 이 예외만 던지고, HTTP 응답으로 바꾸는 일은 web 어댑터가 맡는다.
 * 안쪽 계층이 HTTP(상태 코드)를 모르게 하는 것이 핵심이다.
 */
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}
}
