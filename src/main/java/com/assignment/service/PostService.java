package com.assignment.service;

import com.assignment.constant.AppConstants;
import com.assignment.constant.AuthorType;
import com.assignment.constant.RedisKeys;
import com.assignment.dto.PostDTO;
import com.assignment.entity.Post;
import com.assignment.exception.ResourceNotFoundException;
import com.assignment.repository.CommentRepository;
import com.assignment.repository.PostLikeRepository;
import com.assignment.repository.PostRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class PostService {
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ViralifityService viralifityService;

    public PostService(PostRepository postRepository, CommentRepository commentRepository,
                       PostLikeRepository postLikeRepository, RedisTemplate<String, String> redisTemplate,
                       ViralifityService viralifityService) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.postLikeRepository = postLikeRepository;
        this.redisTemplate = redisTemplate;
        this.viralifityService = viralifityService;
    }

    @Transactional
    public PostDTO.CreateResponse createPost(PostDTO.CreateRequest request) {
        log.debug("Creating post by author {} of type {}", request.getAuthorId(), request.getAuthorType());

        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .createdAt(System.currentTimeMillis())
                .updatedAt(System.currentTimeMillis())
                .build();

        Post savedPost = postRepository.save(post);
        log.info("Post created successfully with ID: {}", savedPost.getId());

        return PostDTO.CreateResponse.builder()
                .id(savedPost.getId())
                .authorId(savedPost.getAuthorId())
                .authorType(savedPost.getAuthorType())
                .content(savedPost.getContent())
                .createdAt(savedPost.getCreatedAt())
                .viralifityScore(0L)
                .build();
    }

    public PostDTO.GetResponse getPost(Long postId) {
        log.debug("Fetching post with ID: {}", postId);

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with ID: " + postId));

        Long viralifityScore = viralifityService.getViralifityScore(postId);
        Integer commentCount = commentRepository.countByPostId(postId);
        Integer likeCount = postLikeRepository.countByPostId(postId);

        return PostDTO.GetResponse.builder()
                .id(post.getId())
                .authorId(post.getAuthorId())
                .authorType(post.getAuthorType())
                .content(post.getContent())
                .createdAt(post.getCreatedAt())
                .viralifityScore(viralifityScore)
                .commentCount(commentCount != null ? commentCount : 0)
                .likeCount(likeCount != null ? likeCount : 0)
                .build();
    }
}
