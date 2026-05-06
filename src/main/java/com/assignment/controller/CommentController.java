package com.assignment.controller;

import com.assignment.dto.CommentDTO;
import com.assignment.service.CommentService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/posts/{postId}/comments")
public class CommentController {
    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    public ResponseEntity<CommentDTO.CreateResponse> createComment(
            @PathVariable Long postId,
            @Valid @RequestBody CommentDTO.CreateRequest request) {
        log.info("POST /api/posts/{}/comments - Creating comment", postId);
        CommentDTO.CreateResponse response = commentService.createComment(postId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
