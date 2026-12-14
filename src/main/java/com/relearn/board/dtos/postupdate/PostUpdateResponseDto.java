package com.relearn.board.dtos.postupdate;

import com.relearn.board.entities.PostEntity;
import java.time.LocalDateTime;

/** 게시글 수정 결과 — 바뀐 글 */
public final class PostUpdateResponseDto {

    private final String id;
    private final String title;
    private final String content;
    private final String authorId;
    private final String authorName;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    /** 모든 값을 받는 생성자 — 보통은 {@link #from(PostEntity)} 를 쓴다 */
    public PostUpdateResponseDto(String id, String title, String content, String authorId, String authorName,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.authorId = authorId;
        this.authorName = authorName;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** 게시글 엔티티 → 수정 결과 */
    public static PostUpdateResponseDto from(PostEntity post) {
        return new PostUpdateResponseDto(post.getId(), post.getTitle(), post.getContent(), post.getAuthor().getId(),
                post.getAuthor().getName(), post.getCreatedAt(), post.getUpdatedAt());
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
