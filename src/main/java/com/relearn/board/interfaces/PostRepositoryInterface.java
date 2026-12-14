package com.relearn.board.interfaces;

import com.relearn.board.entities.PostEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** 게시글 저장소 — 서비스는 이 interface 에만 의존한다(구현: repositories/PostRepository) */
public interface PostRepositoryInterface {

    /** 목록 — 받은 정렬은 무시하고 최신순(작성일 내림차순, 같으면 id 내림차순)으로 한 페이지, 작성자 함께 */
    Page<PostEntity> findAllLatestFirst(Pageable pageable);

    /** id 로 글 찾기 (작성자 함께) */
    Optional<PostEntity> findById(String id);

    /** 글 저장 (새 글 또는 바뀐 제목·본문) — 바로 반영해 작성일·수정일이 채워진 엔티티를 돌려준다 */
    PostEntity save(PostEntity post);

    /** 글 삭제 */
    void delete(PostEntity post);
}
