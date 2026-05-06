package com.assignment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "post_likes", indexes = {
        @Index(name = "idx_like_post", columnList = "postId"),
        @Index(name = "idx_like_user", columnList = "userId"),
        @Index(name = "idx_like_unique", columnList = "postId,userId", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostLike {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long postId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, updatable = false)
    private Long createdAt = System.currentTimeMillis();
}
