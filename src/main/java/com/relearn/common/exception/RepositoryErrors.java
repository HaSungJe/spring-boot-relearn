package com.relearn.common.exception;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 저장소 구현의 DB 오류 → HTTP 오류 변환 */
public final class RepositoryErrors {

    /** 처리하지 못한 DB 오류의 통일 문구 */
    public static final String DB_FAILED = "요청을 처리하지 못했습니다.";

    private RepositoryErrors() {
    }

    /** 이 DB 오류가 해당 제약(유니크·FK) 위반인가 — DB 오류 메시지에 제약 이름이 들어 있는지로 본다 */
    public static boolean isViolationOf(DataAccessException e, String constraintName) {
        String message = e.getMostSpecificCause().getMessage();
        return message != null && message.contains(constraintName);
    }

    /** 처리하지 못한 DB 오류 → 500 통일 문구 (원인은 cause 로 남는다) */
    public static ResponseStatusException failed(DataAccessException e) {
        return new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, DB_FAILED, e);
    }
}
