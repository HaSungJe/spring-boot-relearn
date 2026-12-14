package com.relearn.board.entities;

import com.relearn.common.entities.BaseTimeEntity;
import com.relearn.common.entities.Uuid32;
import com.relearn.user.entities.UserEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 게시글 */
@Entity
@Table(name = "posts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostEntity extends BaseTimeEntity {

    /** PK — UUID 에서 '-' 를 뺀 32자 */
    @Id
    @Uuid32
    @Column(length = 32)
    private String id;

    /** 작성자 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity author;

    /** 제목 */
    @Column(nullable = false, length = 100)
    private String title;

    /** 본문 */
    @Column(nullable = false, columnDefinition = "text")
    private String content;

    /** 새 게시글 */
    public static PostEntity create(UserEntity author, String title, String content) {
        PostEntity post = new PostEntity();
        post.author = author;
        post.title = title;
        post.content = content;
        return post;
    }

    /** 제목·본문 전체 교체 */
    public void update(String title, String content) {
        this.title = title;
        this.content = content;
    }
}
