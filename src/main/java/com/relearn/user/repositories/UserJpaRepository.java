package com.relearn.user.repositories;

import com.relearn.user.entities.UserEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** 회원 테이블 Spring Data 저장소 — UserRepository 안에서만 쓴다 */
public interface UserJpaRepository extends JpaRepository<UserEntity, String> {

    /** 아이디로 회원 찾기 */
    Optional<UserEntity> findByLoginId(String loginId);

    /** 아이디 사용 여부 */
    boolean existsByLoginId(String loginId);
}
