package com.relearn.user.dtos.signup;

import com.relearn.user.entities.UserEntity;
import java.time.LocalDate;

/** 회원가입 결과 */
public final class SignupResponseDto {

    private final String id;
    private final String loginId;
    private final String name;
    private final LocalDate birth;

    /** 모든 값을 받는 생성자 — 보통은 {@link #from(UserEntity)} 를 쓴다 */
    public SignupResponseDto(String id, String loginId, String name, LocalDate birth) {
        this.id = id;
        this.loginId = loginId;
        this.name = name;
        this.birth = birth;
    }

    /** 회원 엔티티 → 응답 */
    public static SignupResponseDto from(UserEntity user) {
        return new SignupResponseDto(user.getId(), user.getLoginId(), user.getName(), user.getBirth());
    }

    public String getId() { return id; }
    public String getLoginId() { return loginId; }
    public String getName() { return name; }
    public LocalDate getBirth() { return birth; }
}
