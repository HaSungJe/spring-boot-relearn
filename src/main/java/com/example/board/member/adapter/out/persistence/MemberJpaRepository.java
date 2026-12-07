package com.example.board.member.adapter.out.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA 리포지토리. 인터페이스만 선언하면 구현체는 Spring 이 런타임에 만들어준다.
 * 메서드 이름(findByEmail, existsByEmail)만 보고 쿼리를 자동 생성한다.
 */
public interface MemberJpaRepository extends JpaRepository<MemberJpaEntity, Long> {

	Optional<MemberJpaEntity> findByEmail(String email);

	boolean existsByEmail(String email);
}
