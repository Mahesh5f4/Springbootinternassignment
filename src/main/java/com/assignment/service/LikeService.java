package com.assignment.service;

import com.assignment.constant.AppConstants;
import com.assignment.constant.AuthorType;
import com.assignment.constant.RedisKeys;
import com.assignment.dto.LikeDTO;
import com.assignment.entity.Post;
import com.assignment.entity.PostLike;
import com.assignment.exception.ResourceNotFoundException;
import com.assignment.repository.PostLikeRepository;
import com.assignment.repository.PostRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class LikeService {
    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final ViralifityService viralifityService;
    private final NotificationService notificationService;

    public LikeService(PostRepository postRepository, PostLikeRepository postLikeRepository,
                       RedisTemplate<String, String> redisTemplate, ViralifityService viralifityService,
                       NotificationService notificationService) {
        this.postRepository = postRepository;
        this.postLikeRepository = postLikeRepository;
        this.redisTemplate = redisTemplate;
        this.viralifityService = viralifityService;
        this.notificationService = notificationService;
    }

    @Transactional
    public LikeDTO.CreateResponse likePost(Long postId, LikeDTO.CreateRequest request) {
        log.debug("User {} liking post {}", request.getUserId(), postId);

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with ID: " + postId));

        // Check if already liked
        if (postLikeRepository.findByPostIdAndUserId(postId, request.getUserId()).isPresent()) {
            log.debug("User {} already liked post {}", request.getUserId(), postId);
            return LikeDTO.CreateResponse.builder()
                    .postId(postId)
                    .userId(request.getUserId())
                    .message("Post already liked")
                    .viralifityScore(viralifityService.getViralifityScore(postId))
                    .build();
        }

        // Save like to database
        PostLike like = PostLike.builder()
                .postId(postId)
                .userId(request.getUserId())
                .createdAt(System.currentTimeMillis())
                .build();

        postLikeRepository.save(like);
        log.info("Like created for post {} by user {}", postId, request.getUserId());

        // Update virality score
        Long viralifityScore = viralifityService.incrementLikeVirality(postId);

        // Handle notification
        notificationService.handleLikeNotification(post, request.getUserId());

        return LikeDTO.CreateResponse.builder()
                .postId(postId)
                .userId(request.getUserId())
                .viralifityScore(viralifityScore)
                .message("Post liked successfully")
                .build();
    }
}
