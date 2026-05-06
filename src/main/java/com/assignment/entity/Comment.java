package com.assignment.entity;

import com.assignment.constant.AuthorType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "comments", indexes = {
        @Index(name = "idx_comment_post", columnList = "postId"),
        @Index(name = "idx_comment_parent", columnList = "parentCommentId"),
        @Index(name = "idx_comment_author", columnList = "authorId"),
        @Index(name = "idx_comment_depth", columnList = "depthLevel")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long postId;

    @Column
    private Long parentCommentId;

    @Column(nullable = false)
    private Long authorId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private AuthorType authorType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private Integer depthLevel = 0;

    @Column(nullable = false, updatable = false)
    private Long createdAt = System.currentTimeMillis();

    @Column(nullable = false)
    private Long updatedAt = System.currentTimeMillis();
}
