package com.relearn.board;

import com.relearn.board.dtos.postcreate.PostCreateRequestDto;
import com.relearn.board.dtos.postcreate.PostCreateResponseDto;
import com.relearn.board.dtos.postdetail.PostDetailResponseDto;
import com.relearn.board.dtos.postlist.PostListResponseDto;
import com.relearn.board.dtos.postupdate.PostUpdateRequestDto;
import com.relearn.board.dtos.postupdate.PostUpdateResponseDto;
import com.relearn.common.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 게시판 API */
@Tag(name = "게시판")
@RestController
@RequestMapping("/api/v1/board")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    /** 게시글 목록 (최신순) */
    @GetMapping
    @Operation(summary = "게시글 목록")
    public Page<PostListResponseDto> getPosts(@PageableDefault(size = 10) Pageable pageable) {
        return boardService.getPosts(pageable);
    }

    /** 게시글 상세 */
    @GetMapping("/{id}")
    @Operation(summary = "게시글 상세")
    public PostDetailResponseDto getPost(@PathVariable String id) {
        return boardService.getPost(id);
    }

    /** 게시글 등록 */
    @PostMapping
    @Operation(summary = "게시글 등록")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<PostCreateResponseDto> create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PostCreateRequestDto request) {
        PostCreateResponseDto response = boardService.create(jwt.getSubject(), request);
        return ResponseEntity.created(URI.create("/api/v1/board/" + response.getId())).body(response);
    }

    /** 게시글 수정 — 작성자 본인만 */
    @PutMapping("/{id}")
    @Operation(summary = "게시글 수정")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public PostUpdateResponseDto update(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody PostUpdateRequestDto request) {
        return boardService.update(jwt.getSubject(), id, request);
    }

    /** 게시글 삭제 — 작성자 본인만 */
    @DeleteMapping("/{id}")
    @Operation(summary = "게시글 삭제")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        boardService.delete(jwt.getSubject(), id);
        return ResponseEntity.noContent().build();
    }
}
