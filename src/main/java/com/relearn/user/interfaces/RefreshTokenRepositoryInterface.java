package com.relearn.user.interfaces;

import com.relearn.user.entities.RefreshTokenEntity;
import java.util.Optional;

/** refresh 토큰 저장소 — 서비스는 이 interface 에만 의존한다(구현: repositories/RefreshTokenRepository) */
public interface RefreshTokenRepositoryInterface {

    /** 해시로 refresh 토큰 찾기 */
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    /** refresh 토큰 저장 (새 행 또는 바뀐 만료 시각) */
    RefreshTokenEntity save(RefreshTokenEntity token);
}
