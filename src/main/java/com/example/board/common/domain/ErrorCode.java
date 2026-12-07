package com.example.board.common.domain;

/**
 * 클라이언트에게 내려가는 에러 코드와 기본 메시지.
 * 응답 JSON 의 {@code code} 값이 이 enum 의 이름이 된다.
 */
public enum ErrorCode {

	INVALID_INPUT(ErrorType.INVALID, "입력값이 올바르지 않습니다."),

	UNAUTHORIZED(ErrorType.UNAUTHENTICATED, "인증이 필요합니다."),
	INVALID_CREDENTIALS(ErrorType.UNAUTHENTICATED, "이메일 또는 비밀번호가 올바르지 않습니다."),

	ACCESS_DENIED(ErrorType.FORBIDDEN, "권한이 없습니다."),
	POST_ACCESS_DENIED(ErrorType.FORBIDDEN, "본인이 작성한 글만 수정·삭제할 수 있습니다."),

	RESOURCE_NOT_FOUND(ErrorType.NOT_FOUND, "요청한 경로를 찾을 수 없습니다."),
	MEMBER_NOT_FOUND(ErrorType.NOT_FOUND, "회원을 찾을 수 없습니다."),
	POST_NOT_FOUND(ErrorType.NOT_FOUND, "게시글을 찾을 수 없습니다."),

	METHOD_NOT_ALLOWED(ErrorType.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
	UNSUPPORTED_MEDIA_TYPE(ErrorType.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 Content-Type 입니다. application/json 으로 보내주세요."),

	DUPLICATE_EMAIL(ErrorType.CONFLICT, "이미 사용 중인 이메일입니다."),

	INTERNAL_ERROR(ErrorType.INTERNAL, "서버 오류가 발생했습니다.");

	private final ErrorType type;
	private final String message;

	ErrorCode(ErrorType type, String message) {
		this.type = type;
		this.message = message;
	}

	public ErrorType getType() {
		return type;
	}

	public String getMessage() {
		return message;
	}
}
