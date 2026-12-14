package com.relearn.board.dtos.postlist;

import com.relearn.board.entities.PostEntity;
import java.time.LocalDateTime;

/** 게시글 목록 항목 */
public final class PostListResponseDto {

    private final String id;
    private final String title;
    private final String authorName;
    private final LocalDateTime createdAt;

    /** 모든 값을 받는 생성자 — 보통은 {@link #from(PostEntity)} 를 쓴다 */
    public PostListResponseDto(String id, String title, String authorName, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.authorName = authorName;
        this.createdAt = createdAt;
    }

    /** 게시글 엔티티 → 목록 항목 (작성자를 함께 읽은 엔티티여야 한다) */
    public static PostListResponseDto from(PostEntity post) {
        return new PostListResponseDto(post.getId(), post.getTitle(), post.getAuthor().getName(), post.getCreatedAt());
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthorName() { return authorName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
