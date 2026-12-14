package com.relearn.board.dtos.postupdate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 게시글 수정 요청 — 제목·본문 전체 교체 */
public final class PostUpdateRequestDto {

    @Schema(description = "제목 (100자 이하)", example = "고친 제목")
    @Size(max = 100, message = "제목은 100자 이하여야 합니다.")
    @NotBlank(message = "제목을 입력해 주세요.")
    private final String title;

    @Schema(description = "본문", example = "고친 본문")
    @NotBlank(message = "본문을 입력해 주세요.")
    private final String content;

    /** 요청 JSON 도 이 생성자로 만들어진다 — Jackson 이 매개변수 이름과 JSON 키를 맞춘다 */
    public PostUpdateRequestDto(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public String getTitle() { return title; }
    public String getContent() { return content; }
}
