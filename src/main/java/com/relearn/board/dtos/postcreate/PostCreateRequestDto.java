package com.relearn.board.dtos.postcreate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 게시글 등록 요청 */
public final class PostCreateRequestDto {

    @Schema(description = "제목 (100자 이하)", example = "첫 글입니다")
    @Size(max = 100, message = "제목은 100자 이하여야 합니다.")
    @NotBlank(message = "제목을 입력해 주세요.")
    private final String title;

    @Schema(description = "본문", example = "안녕하세요.")
    @NotBlank(message = "본문을 입력해 주세요.")
    private final String content;

    /** 요청 JSON 도 이 생성자로 만들어진다 — Jackson 이 매개변수 이름과 JSON 키를 맞춘다 */
    public PostCreateRequestDto(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public String getTitle() { return title; }
    public String getContent() { return content; }
}
