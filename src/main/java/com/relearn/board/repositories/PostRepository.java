package com.relearn.board.repositories;

import com.relearn.board.entities.PostEntity;
import com.relearn.board.interfaces.PostRepositoryInterface;
import com.relearn.common.exception.RepositoryErrors;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** 게시글 저장소 구현 — Spring Data JPA 로 읽고 쓰고, DB 오류를 HTTP 오류로 바꾼다 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class PostRepository implements PostRepositoryInterface {

    /** 최신순 — 작성일이 같으면 id 로 순서를 고정한다(id 는 무작위라 작성 순서와는 무관, 페이지가 흔들리지 않게 하는 용도) */
    private static final Sort LATEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final PostJpaRepository postJpaRepository;

    /** 목록 — 받은 정렬은 무시하고 최신순으로 고정 */
    @Override
    public Page<PostEntity> findAllLatestFirst(Pageable pageable) {
        try {
            Pageable latestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), LATEST_FIRST);
            return postJpaRepository.findAllBy(latestFirst);
        } catch (DataAccessException e) {
            log.error("게시글 목록 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** id 로 글 찾기 (작성자 함께) */
    @Override
    public Optional<PostEntity> findById(String id) {
        try {
            return postJpaRepository.findWithAuthorById(id);
        } catch (DataAccessException e) {
            log.error("게시글 조회 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** 글 저장 — saveAndFlush 로 바로 반영해야 수정일(@LastModifiedDate)이 새 값으로 채워지고 DB 오류도 여기서 잡힌다 */
    @Override
    @Transactional
    public PostEntity save(PostEntity post) {
        try {
            return postJpaRepository.saveAndFlush(post);
        } catch (DataAccessException e) {
            log.error("게시글 저장 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }

    /** 글 삭제 — flush 로 바로 반영해 DB 오류를 여기서 잡는다 */
    @Override
    @Transactional
    public void delete(PostEntity post) {
        try {
            postJpaRepository.delete(post);
            postJpaRepository.flush();
        } catch (DataAccessException e) {
            log.error("게시글 삭제 실패", e);
            throw RepositoryErrors.failed(e);
        }
    }
}
