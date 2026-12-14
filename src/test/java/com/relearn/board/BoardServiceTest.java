package com.relearn.board;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.relearn.board.dtos.postcreate.PostCreateRequestDto;
import com.relearn.board.dtos.postlist.PostListResponseDto;
import com.relearn.board.dtos.postupdate.PostUpdateRequestDto;
import com.relearn.board.dtos.postupdate.PostUpdateResponseDto;
import com.relearn.board.entities.PostEntity;
import com.relearn.board.interfaces.PostRepositoryInterface;
import com.relearn.support.IntegrationTestSupport;
import com.relearn.user.entities.UserEntity;
import com.relearn.user.interfaces.UserRepositoryInterface;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 게시판 service 테스트 — 실제 DB 로 본인 확인과 작성자 함께 읽기를 확인한다 */
class BoardServiceTest extends IntegrationTestSupport {

    /** 만들어질 수 없는 PK (UUID v4 는 13번째 자리가 4) */
    private static final String MISSING_ID = "0".repeat(32);

    @Autowired
    private BoardService boardService;

    @Autowired
    private PostRepositoryInterface postRepository;

    @Autowired
    private UserRepositoryInterface userRepository;

    private String writerId;
    private String otherId;

    @BeforeEach
    void setUpUsers() {
        writerId = userRepository.save(UserEntity.create("writer", "hash", "작성자", LocalDate.of(1990, 1, 31))).getId();
        otherId = userRepository.save(UserEntity.create("other", "hash", "다른회원", LocalDate.of(1991, 2, 28))).getId();
    }

    private String createPost(String title) {
        return boardService.create(writerId, new PostCreateRequestDto(title, "본문")).getId();
    }

    @Test
    void 목록은_보낸_정렬과_무관하게_최신순이고_작성자_이름과_페이지_정보를_준다() {
        createPost("첫번째");
        createPost("두번째");
        createPost("세번째");

        Page<PostListResponseDto> page = boardService.getPosts(PageRequest.of(0, 2, Sort.by("id").ascending()));

        assertThat(page.getContent()).extracting(PostListResponseDto::getTitle).containsExactly("세번째", "두번째");
        assertThat(page.getContent()).extracting(PostListResponseDto::getAuthorName).containsOnly("작성자");
        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getTotalPages()).isEqualTo(2);
    }

    @Test
    void 없는_글을_보면_404() {
        assertThatThrownBy(() -> boardService.getPost(MISSING_ID))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(e.getReason()).isEqualTo("게시글을 찾을 수 없습니다.");
                });
    }

    @Test
    void 작성자가_자기_글을_고치면_제목과_본문이_바뀐다() {
        String postId = createPost("원래 제목");

        PostUpdateResponseDto response = boardService.update(writerId, postId, new PostUpdateRequestDto("고친 제목", "고친 본문"));

        assertThat(response.getTitle()).isEqualTo("고친 제목");
        assertThat(response.getContent()).isEqualTo("고친 본문");
        assertThat(response.getAuthorName()).isEqualTo("작성자");
        assertThat(response.getUpdatedAt()).isAfterOrEqualTo(response.getCreatedAt());
        PostEntity saved = postRepository.findById(postId).orElseThrow();
        assertThat(saved.getTitle()).isEqualTo("고친 제목");
        assertThat(saved.getContent()).isEqualTo("고친 본문");
    }

    @Test
    void 남의_글을_고치면_403이고_내용은_그대로다() {
        String postId = createPost("원래 제목");

        assertThatThrownBy(() -> boardService.update(otherId, postId, new PostUpdateRequestDto("남이 고친 제목", "남이 고친 본문")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(e.getReason()).isEqualTo("본인이 쓴 글만 수정할 수 있습니다.");
                });
        PostEntity saved = postRepository.findById(postId).orElseThrow();
        assertThat(saved.getTitle()).isEqualTo("원래 제목");
        assertThat(saved.getContent()).isEqualTo("본문");
    }

    @Test
    void 작성자가_자기_글을_지우면_DB에서_사라진다() {
        String postId = createPost("지울 글");

        boardService.delete(writerId, postId);

        assertThat(postRepository.findById(postId)).isEmpty();
    }

    @Test
    void 남의_글을_지우면_403이고_글은_그대로다() {
        String postId = createPost("남의 글");

        assertThatThrownBy(() -> boardService.delete(otherId, postId))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(e.getReason()).isEqualTo("본인이 쓴 글만 삭제할 수 있습니다.");
                });
        assertThat(postRepository.findById(postId)).isPresent();
    }
}
