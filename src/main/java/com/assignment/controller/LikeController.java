package com.assignment.controller;

import com.assignment.dto.LikeDTO;
import com.assignment.service.LikeService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/posts/{postId}/like")
public class LikeController {
    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @PostMapping
    public ResponseEntity<LikeDTO.CreateResponse> likePost(
            @PathVariable Long postId,
            @Valid @RequestBody LikeDTO.CreateRequest request) {
        log.info("POST /api/posts/{}/like - User {} liking post", postId, request.getUserId());
        LikeDTO.CreateResponse response = likeService.likePost(postId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
