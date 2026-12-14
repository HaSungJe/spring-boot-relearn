package com.relearn.board;

import com.relearn.board.dtos.postcreate.PostCreateRequestDto;
import com.relearn.board.dtos.postcreate.PostCreateResponseDto;
import com.relearn.board.dtos.postdetail.PostDetailResponseDto;
import com.relearn.board.dtos.postlist.PostListResponseDto;
import com.relearn.board.dtos.postupdate.PostUpdateRequestDto;
import com.relearn.board.dtos.postupdate.PostUpdateResponseDto;
import com.relearn.board.entities.PostEntity;
import com.relearn.board.interfaces.PostRepositoryInterface;
import com.relearn.user.entities.UserEntity;
import com.relearn.user.interfaces.UserRepositoryInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 게시글 목록 · 상세 · 등록 · 수정 · 삭제 — DB 는 interfaces 의 저장소로만 다룬다 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {

    private static final String NOT_FOUND = "게시글을 찾을 수 없습니다.";

    private final PostRepositoryInterface postRepository;
    private final UserRepositoryInterface userRepository;

    /** 게시글 목록 — 클라이언트가 보낸 정렬은 무시하고 최신순으로 고정 */
    public Page<PostListResponseDto> getPosts(Pageable pageable) {
        // ① 정렬 고정(최신순) → ② 목록 조회 → ③ 목록 반환
        return postRepository.findAllLatestFirst(pageable).map(PostListResponseDto::from);
    }

    /** 게시글 상세 */
    public PostDetailResponseDto getPost(String id) {
        // ① 글 찾기
        PostEntity post = postRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NOT_FOUND));
        // ② 상세 반환
        return PostDetailResponseDto.from(post);
    }

    /** 게시글 등록 */
    @Transactional
    public PostCreateResponseDto create(String userId, PostCreateRequestDto request) {
        // ① 작성자 찾기
        UserEntity author = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "회원 정보를 찾을 수 없습니다."));
        // ② 글 저장
        PostEntity post = postRepository.save(PostEntity.create(author, request.getTitle(), request.getContent()));
        // ③ 저장된 글 반환 (Location 헤더는 controller)
        return PostCreateResponseDto.from(post);
    }

    /** 게시글 수정 — 작성자 본인만 */
    @Transactional
    public PostUpdateResponseDto update(String userId, String id, PostUpdateRequestDto request) {
        // ① 글 찾기
        PostEntity post = postRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NOT_FOUND));
        // ② 본인 확인
        if (!post.getAuthor().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 쓴 글만 수정할 수 있습니다.");
        }
        // ③ 내용 교체
        post.update(request.getTitle(), request.getContent());
        PostEntity updated = postRepository.save(post);
        // ④ 바뀐 글 반환
        return PostUpdateResponseDto.from(updated);
    }

    /** 게시글 삭제 — 작성자 본인만 */
    @Transactional
    public void delete(String userId, String id) {
        // ① 글 찾기
        PostEntity post = postRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NOT_FOUND));
        // ② 본인 확인
        if (!post.getAuthor().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인이 쓴 글만 삭제할 수 있습니다.");
        }
        // ③ 글 삭제
        postRepository.delete(post);
    }
}
