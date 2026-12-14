package com.relearn.user.repositories;

import com.relearn.user.entities.RefreshTokenEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** refresh 토큰 테이블 Spring Data 저장소 — RefreshTokenRepository 안에서만 쓴다 */
public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenEntity, String> {

    /** 해시로 refresh 행 찾기 */
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);
}
