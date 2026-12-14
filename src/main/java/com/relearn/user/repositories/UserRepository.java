package com.relearn.user.repositories;

import com.relearn.common.exception.RepositoryErrors;
import com.relearn.user.entities.UserEntity;
import com.relearn.user.interfaces.UserRepositoryInterface;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 회원 저장소 구현 — Spring Data JPA 로 읽고 쓰고, DB 오류를 HTTP 오류로 바꾼다 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRepository implements UserRepositoryInterface {

    private static final String UK_LOGIN_ID = "uk_users_login_id";

    private final UserJpaRepository userJpaRepository;

    /** 아이디 사용 여부 */
    @Override
    public boolean existsByLoginId(String loginId) {
        try {
            return userJpaRepository.existsByLoginId(loginId);
        } catch (DataAccessException e) {
            log.error("회원 아이디 사용 여부 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** 아이디로 회원 찾기 */
    @Override
    public Optional<UserEntity> findByLoginId(String loginId) {
        try {
            return userJpaRepository.findByLoginId(loginId);
        } catch (DataAccessException e) {
            log.error("아이디로 회원 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** id 로 회원 찾기 */
    @Override
    public Optional<UserEntity> findById(String id) {
        try {
            return userJpaRepository.findById(id);
        } catch (DataAccessException e) {
            log.error("id 로 회원 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** 회원 저장 — 동시 가입으로 아이디 유니크에 걸리면 409 */
    @Override
    @Transactional
    public UserEntity save(UserEntity user) {
        try {
            return userJpaRepository.saveAndFlush(user);
        } catch (DataAccessException e) {
            if (RepositoryErrors.isViolationOf(e, UK_LOGIN_ID)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 아이디입니다.");
            }
            log.error("회원 저장 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }
}
