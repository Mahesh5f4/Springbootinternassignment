package com.assignment.dto;

import com.assignment.constant.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

public class CommentDTO {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateRequest {
        @NotNull(message = "Author ID cannot be null")
        private Long authorId;

        @NotNull(message = "Author type cannot be null")
        private AuthorType authorType;

        @NotBlank(message = "Content cannot be blank")
        private String content;

        private Long parentCommentId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CreateResponse {
        private Long id;
        private Long postId;
        private Long parentCommentId;
        private Long authorId;
        private AuthorType authorType;
        private String content;
        private Integer depthLevel;
        private Long createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GetResponse {
        private Long id;
        private Long postId;
        private Long parentCommentId;
        private Long authorId;
        private AuthorType authorType;
        private String content;
        private Integer depthLevel;
        private Long createdAt;
    }
}
