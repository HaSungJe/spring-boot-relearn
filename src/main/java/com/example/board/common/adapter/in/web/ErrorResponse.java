package com.example.board.common.adapter.in.web;

import com.example.board.common.domain.ErrorCode;
import com.example.board.common.domain.ErrorType;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * 모든 에러 응답의 공통 형식.
 * <pre>
 * { "status": 400, "code": "INVALID_INPUT", "message": "...", "errors": [ { "field": "email", "message": "..." } ] }
 * </pre>
 * errors 는 필드 오류가 없으면 빈 배열이다.
 */
public record ErrorResponse(int status, String code, String message, List<FieldErrorDetail> errors) {

	public record FieldErrorDetail(String field, String message) {
	}

	public static ErrorResponse of(ErrorCode errorCode) {
		return of(errorCode, List.of());
	}

	public static ErrorResponse of(ErrorCode errorCode, List<FieldErrorDetail> errors) {
		return new ErrorResponse(httpStatusOf(errorCode.getType()).value(), errorCode.name(), errorCode.getMessage(),
				errors);
	}

	/** 도메인의 에러 종류(ErrorType) → HTTP 상태 코드. HTTP 를 아는 것은 web 어댑터뿐이다. */
	static HttpStatus httpStatusOf(ErrorType type) {
		return switch (type) {
			case INVALID -> HttpStatus.BAD_REQUEST;
			case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
			case FORBIDDEN -> HttpStatus.FORBIDDEN;
			case NOT_FOUND -> HttpStatus.NOT_FOUND;
			case METHOD_NOT_ALLOWED -> HttpStatus.METHOD_NOT_ALLOWED;
			case UNSUPPORTED_MEDIA_TYPE -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
			case CONFLICT -> HttpStatus.CONFLICT;
			case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
		};
	}
}
