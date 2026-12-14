package com.relearn.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 문자열의 UTF-8 바이트 수 상한. null 은 통과(필수 여부는 @NotBlank 가 본다) */
@Documented
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MaxUtf8BytesValidator.class)
public @interface MaxUtf8Bytes {

    /** 최대 바이트 수 */
    int value();

    /** 검증 실패 메시지 */
    String message() default "UTF-8 기준 {value}바이트 이하여야 합니다.";

    /** 검증 그룹 */
    Class<?>[] groups() default {};

    /** 페이로드 */
    Class<? extends Payload>[] payload() default {};
}
