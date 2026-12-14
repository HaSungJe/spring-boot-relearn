package com.relearn.common.entities;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import org.hibernate.annotations.IdGeneratorType;

/** PK 를 UUID 에서 '-' 를 뺀 32자 문자열로 INSERT 직전에 만든다 — `@Id String id` 에 붙인다 */
@IdGeneratorType(Uuid32Generator.class)
@Retention(RUNTIME)
@Target(FIELD)
public @interface Uuid32 {
}
