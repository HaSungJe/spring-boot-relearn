package com.relearn.user.repositories;

import com.relearn.common.exception.RepositoryErrors;
import com.relearn.user.entities.RefreshTokenEntity;
import com.relearn.user.interfaces.RefreshTokenRepositoryInterface;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** refresh 토큰 저장소 구현 — Spring Data JPA 로 읽고 쓰고, DB 오류를 HTTP 오류로 바꾼다 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class RefreshTokenRepository implements RefreshTokenRepositoryInterface {

    private final RefreshTokenJpaRepository refreshTokenJpaRepository;

    /** 해시로 refresh 토큰 찾기 */
    @Override
    public Optional<RefreshTokenEntity> findByTokenHash(String tokenHash) {
        try {
            return refreshTokenJpaRepository.findByTokenHash(tokenHash);
        } catch (DataAccessException e) {
            log.error("refresh 토큰 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** refresh 토큰 저장 — saveAndFlush 로 바로 반영해 DB 오류를 여기서 잡는다 */
    @Override
    @Transactional
    public RefreshTokenEntity save(RefreshTokenEntity token) {
        try {
            return refreshTokenJpaRepository.saveAndFlush(token);
        } catch (DataAccessException e) {
            log.error("refresh 토큰 저장 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }
}
