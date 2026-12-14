package com.relearn.user.interfaces;

import com.relearn.user.entities.UserEntity;
import java.util.Optional;

/** 회원 저장소 — 서비스는 이 interface 에만 의존한다(구현: repositories/UserRepository) */
public interface UserRepositoryInterface {

    /** 아이디 사용 여부 */
    boolean existsByLoginId(String loginId);

    /** 아이디로 회원 찾기 */
    Optional<UserEntity> findByLoginId(String loginId);

    /** id 로 회원 찾기 */
    Optional<UserEntity> findById(String id);

    /** 회원 저장 — id 가 채워진 엔티티를 돌려준다 */
    UserEntity save(UserEntity user);
}
