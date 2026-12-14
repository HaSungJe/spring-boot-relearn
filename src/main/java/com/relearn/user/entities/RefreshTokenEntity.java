package com.relearn.user.entities;

import com.relearn.common.entities.BaseTimeEntity;
import com.relearn.common.entities.Uuid32;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 로그인한 기기 하나의 refresh 토큰 (원문 대신 해시) */
@Entity
@Table(name = "refresh_tokens",
        uniqueConstraints = @UniqueConstraint(name = "uk_refresh_tokens_token_hash", columnNames = "token_hash"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshTokenEntity extends BaseTimeEntity {

    /** PK — UUID 에서 '-' 를 뺀 32자 */
    @Id
    @Uuid32
    @Column(length = 32)
    private String id;

    /** 토큰 주인 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    /** 토큰 원문의 SHA-256 hex */
    @Column(nullable = false, length = 64)
    private String tokenHash;

    /** 만료 시각 */
    @Column(nullable = false)
    private Instant expiresAt;

    /** 새 refresh 토큰 */
    public static RefreshTokenEntity issue(UserEntity user, String tokenHash, Instant expiresAt) {
        RefreshTokenEntity token = new RefreshTokenEntity();
        token.user = user;
        token.tokenHash = tokenHash;
        token.expiresAt = expiresAt;
        return token;
    }

    /** 만료 시각 변경 */
    public void changeExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
}
