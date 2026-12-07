package com.example.board.common.adapter.in.web;

import com.example.board.common.adapter.in.web.ErrorResponse.FieldErrorDetail;
import com.example.board.common.domain.BusinessException;
import com.example.board.common.domain.ErrorCode;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 전역 예외 처리기. 모든 컨트롤러(와 Security 필터)에서 난 예외를 여기서 응답으로 바꾼다.
 * 어떤 예외가 나든 응답은 항상 {@link ErrorResponse} 형식이 되게 한다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	/** 도메인·애플리케이션이 던진 비즈니스 예외 */
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
		return toResponse(ErrorResponse.of(e.getErrorCode()));
	}

	/** @Valid @RequestBody 검증 실패 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(MethodArgumentNotValidException e) {
		List<FieldErrorDetail> errors = e.getBindingResult()
			.getFieldErrors()
			.stream()
			.map(error -> new FieldErrorDetail(error.getField(), error.getDefaultMessage()))
			.toList();
		return toResponse(ErrorResponse.of(ErrorCode.INVALID_INPUT, errors));
	}

	/** @RequestParam, @PathVariable 에 붙은 제약(@Min 등) 검증 실패 */
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ErrorResponse> handleParameterValidation(HandlerMethodValidationException e) {
		List<FieldErrorDetail> errors = e.getParameterValidationResults()
			.stream()
			.flatMap(result -> result.getResolvableErrors()
				.stream()
				.map(error -> new FieldErrorDetail(result.getMethodParameter().getParameterName(),
						error.getDefaultMessage())))
			.toList();
		return toResponse(ErrorResponse.of(ErrorCode.INVALID_INPUT, errors));
	}

	/** JSON 문법 오류, 빈 본문, 타입이 맞지 않는 값 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException e) {
		return toResponse(ErrorResponse.of(ErrorCode.INVALID_INPUT));
	}

	/** /api/posts/abc 처럼 경로·쿼리 값의 타입이 맞지 않음 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
		return toResponse(ErrorResponse.of(ErrorCode.INVALID_INPUT,
				List.of(new FieldErrorDetail(e.getName(), "형식이 올바르지 않습니다."))));
	}

	/** 필수 쿼리 파라미터 누락 */
	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException e) {
		return toResponse(ErrorResponse.of(ErrorCode.INVALID_INPUT,
				List.of(new FieldErrorDetail(e.getParameterName(), "필수 값입니다."))));
	}

	/** JSON 이 아닌 Content-Type 으로 보냄 (예: form-urlencoded, text/plain) */
	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException e) {
		return toResponse(ErrorResponse.of(ErrorCode.UNSUPPORTED_MEDIA_TYPE));
	}

	/** 없는 경로 */
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e) {
		return toResponse(ErrorResponse.of(ErrorCode.RESOURCE_NOT_FOUND));
	}

	/** 지원하지 않는 HTTP 메서드 */
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
		return toResponse(ErrorResponse.of(ErrorCode.METHOD_NOT_ALLOWED));
	}

	/** 토큰 없음·만료·위조 (SecurityConfig 의 entryPoint 가 이쪽으로 넘긴다) */
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ErrorResponse> handleAuthentication(AuthenticationException e) {
		return toResponse(ErrorResponse.of(ErrorCode.UNAUTHORIZED));
	}

	/** 인증은 됐지만 권한이 없음 */
	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException e) {
		return toResponse(ErrorResponse.of(ErrorCode.ACCESS_DENIED));
	}

	/**
	 * 위에서 처리하지 않은 나머지 예외.
	 * Spring MVC 가 던지는 예외 중 4xx 성격인 것(클라이언트 실수)은 400 으로 돌려주고,
	 * 그 밖의 진짜 서버 오류만 500 으로 응답한다. 내부 정보는 로그로만 남기고 응답에는 넣지 않는다.
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
		if (e instanceof org.springframework.web.ErrorResponse springError
				&& springError.getStatusCode().is4xxClientError()) {
			log.warn("Client error not mapped explicitly: {}", e.toString());
			return toResponse(ErrorResponse.of(ErrorCode.INVALID_INPUT));
		}
		log.error("Unhandled exception", e);
		return toResponse(ErrorResponse.of(ErrorCode.INTERNAL_ERROR));
	}

	private static ResponseEntity<ErrorResponse> toResponse(ErrorResponse body) {
		return ResponseEntity.status(body.status()).body(body);
	}
}
