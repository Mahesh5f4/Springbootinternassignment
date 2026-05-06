package com.assignment.controller;

import com.assignment.dto.PostDTO;
import com.assignment.service.PostService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/posts")
public class PostController {
    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    public ResponseEntity<PostDTO.CreateResponse> createPost(@Valid @RequestBody PostDTO.CreateRequest request) {
        log.info("POST /api/posts - Creating new post");
        PostDTO.CreateResponse response = postService.createPost(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{postId}")
    public ResponseEntity<PostDTO.GetResponse> getPost(@PathVariable Long postId) {
        log.info("GET /api/posts/{} - Fetching post", postId);
        PostDTO.GetResponse response = postService.getPost(postId);
        return ResponseEntity.ok(response);
    }
}
