package com.relearn.board.repositories;

import com.relearn.board.entities.PostEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** 게시글 테이블 Spring Data 저장소 — PostRepository 안에서만 쓴다. 작성자를 함께 읽어 N+1 을 막는다 */
public interface PostJpaRepository extends JpaRepository<PostEntity, String> {

    /** 목록 — 작성자 함께 */
    @EntityGraph(attributePaths = "author")
    Page<PostEntity> findAllBy(Pageable pageable);

    /** 상세 — 작성자 함께 */
    @EntityGraph(attributePaths = "author")
    Optional<PostEntity> findWithAuthorById(String id);
}
