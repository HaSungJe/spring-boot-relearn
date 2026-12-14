package com.relearn.board;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.relearn.board.entities.PostEntity;
import com.relearn.board.interfaces.PostRepositoryInterface;
import com.relearn.board.repositories.PostJpaRepository;
import com.relearn.support.IntegrationTestSupport;
import com.relearn.user.entities.UserEntity;
import com.relearn.user.interfaces.UserRepositoryInterface;
import com.relearn.user.security.TokenProvider;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** 게시판 HTTP 계층 테스트 — 상태 코드·Location 헤더·검증 응답·Security 401 */
class BoardControllerTest extends IntegrationTestSupport {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private TokenProvider tokenProvider;

    @Autowired
    private UserRepositoryInterface userRepository;

    @Autowired
    private PostRepositoryInterface postRepository;

    /** 행 수 확인용 */
    @Autowired
    private PostJpaRepository postJpaRepository;

    private String accessToken;

    @BeforeEach
    void setUpUser() {
        String userId = userRepository.save(UserEntity.create("writer", "hash", "작성자", LocalDate.of(1990, 1, 31))).getId();
        accessToken = tokenProvider.createAccessToken(userId, Instant.now());
    }

    @Test
    void 로그인한_회원이_등록하면_201과_Location과_작성자_이름() throws Exception {
        String body = """
                {"title": "첫 글", "content": "안녕하세요."}
                """;

        MvcTestResult result = mvc.post().uri("/api/v1/board")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();

        assertThat(result).hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .extractingPath("$.authorName").isEqualTo("작성자");
        String postId = JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.id");
        assertThat(postId).matches("[0-9a-f]{32}");
        assertThat(result).hasHeader(HttpHeaders.LOCATION, "/api/v1/board/" + postId);
        assertThat(postRepository.findById(postId)).get().extracting(PostEntity::getTitle).isEqualTo("첫 글");
    }

    @Test
    void 제목을_비우면_400과_title_사유이고_저장하지_않는다() {
        String body = """
                {"title": "", "content": "안녕하세요."}
                """;

        assertThat(mvc.post().uri("/api/v1/board")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.errors[0].field").isEqualTo("title");
        assertThat(postJpaRepository.count()).isZero();
    }

    @Test
    void 토큰_없이_등록하면_401_ProblemDetail이고_저장하지_않는다() {
        String body = """
                {"title": "첫 글", "content": "안녕하세요."}
                """;

        assertThat(mvc.post().uri("/api/v1/board").contentType(MediaType.APPLICATION_JSON).content(body))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .extractingPath("$.detail").isEqualTo("로그인이 필요합니다.");
        assertThat(postJpaRepository.count()).isZero();
    }
}
