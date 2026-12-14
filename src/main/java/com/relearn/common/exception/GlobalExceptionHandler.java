package com.relearn.common.exception;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** 모든 에러 응답을 ProblemDetail 로 통일한다 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_INPUT = "입력값이 올바르지 않습니다.";

    /** 검증 실패 한 건 — ProblemDetail 의 errors 확장 필드 항목 */
    public record FieldErrorItem(String field, String message) {
    }

    /** 요청 본문 검증 실패 — errors 에 필드별 사유 */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ex.getBody();
        body.setDetail(INVALID_INPUT);
        body.setProperty("errors", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorItem(error.getField(), error.getDefaultMessage()))
                .toList());
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** JSON 문법 오류 · 빈 본문 · 타입이 맞지 않는 값 */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, "요청 본문을 읽을 수 없습니다.");
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** 경로·쿼리 값 타입 오류 (/api/v1/board/abc) */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, INVALID_INPUT);
        body.setProperty("errors", List.of(new FieldErrorItem(ex.getPropertyName(), "형식이 올바르지 않습니다.")));
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    /** 토큰 없음·만료·위조 — SecurityConfig 가 넘긴다 */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
    }

    /** 권한 없음 — SecurityConfig 가 넘긴다 */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "권한이 없습니다.");
    }

    /** 처리하지 못한 나머지 — 원인은 로그로만 남긴다 */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "요청을 처리하지 못했습니다.");
    }
}
