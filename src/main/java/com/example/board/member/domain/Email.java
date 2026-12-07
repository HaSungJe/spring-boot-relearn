package com.example.board.member.domain;

import java.util.Locale;
import java.util.Objects;

/**
 * 이메일 값 객체(Value Object).
 * 생성될 때 앞뒤 공백을 없애고 소문자로 바꾼다. 그래서 "Hong@Example.com" 과 "hong@example.com" 은 같은 값이다.
 * record 는 값이 같으면 equals 도 같다.
 */
public record Email(String value) {

	public Email {
		Objects.requireNonNull(value, "email must not be null");
		value = value.strip().toLowerCase(Locale.ROOT);
	}
}
