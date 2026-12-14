package com.relearn.user.entities;

import com.relearn.common.entities.BaseTimeEntity;
import com.relearn.common.entities.Uuid32;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 회원 */
@Entity
@Table(name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_login_id", columnNames = "login_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserEntity extends BaseTimeEntity {

    /** PK — UUID 에서 '-' 를 뺀 32자 */
    @Id
    @Uuid32
    @Column(length = 32)
    private String id;

    /** 로그인 아이디 */
    @Column(nullable = false, length = 20)
    private String loginId;

    /** BCrypt 해시 */
    @Column(nullable = false, length = 100)
    private String password;

    /** 이름 */
    @Column(nullable = false, length = 50)
    private String name;

    /** 생년월일 */
    @Column(nullable = false)
    private LocalDate birth;

    /** 새 회원 — password 는 해시를 넘긴다 */
    public static UserEntity create(String loginId, String passwordHash, String name, LocalDate birth) {
        UserEntity user = new UserEntity();
        user.loginId = loginId;
        user.password = passwordHash;
        user.name = name;
        user.birth = birth;
        return user;
    }
}
