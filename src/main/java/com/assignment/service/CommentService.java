package com.assignment.service;

import com.assignment.constant.AppConstants;
import com.assignment.constant.AuthorType;
import com.assignment.constant.RedisKeys;
import com.assignment.dto.CommentDTO;
import com.assignment.entity.Comment;
import com.assignment.entity.Post;
import com.assignment.exception.ConcurrencyLimitExceededException;
import com.assignment.exception.InvalidCommentDepthException;
import com.assignment.exception.ResourceNotFoundException;
import com.assignment.repository.CommentRepository;
import com.assignment.repository.PostRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class CommentService {
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final NotificationService notificationService;
    private final ViralifityService viralifityService;

    public CommentService(CommentRepository commentRepository, PostRepository postRepository,
                          RedisTemplate<String, String> redisTemplate, NotificationService notificationService,
                          ViralifityService viralifityService) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.redisTemplate = redisTemplate;
        this.notificationService = notificationService;
        this.viralifityService = viralifityService;
    }

    @Transactional
    public CommentDTO.CreateResponse createComment(Long postId, CommentDTO.CreateRequest request) {
        log.debug("Creating comment on post {} by author {}", postId, request.getAuthorId());

        // Step 1: Validate post exists
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found with ID: " + postId));

        // Step 2: Validate comment depth BEFORE any Redis operations
        Integer depthLevel = 0;
        if (request.getParentCommentId() != null) {
            Comment parentComment = commentRepository.findById(request.getParentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent comment not found"));
            depthLevel = parentComment.getDepthLevel() + 1;

            if (depthLevel > AppConstants.MAX_COMMENT_DEPTH) {
                log.warn("Comment depth {} exceeds maximum allowed {}", depthLevel, AppConstants.MAX_COMMENT_DEPTH);
                throw new InvalidCommentDepthException(
                        String.format("Comment depth cannot exceed %d", AppConstants.MAX_COMMENT_DEPTH));
            }
        }

        // Step 3: CRITICAL CONCURRENCY PROTECTION - Handle bot comment horizontal cap
        // This MUST happen BEFORE database save to prevent race conditions
        if (AuthorType.BOT.equals(request.getAuthorType())) {
            validateAndIncrementBotCommentCount(postId);
        }

        // Step 4: DATABASE SAVE - Now safe to persist to database
        Comment comment = Comment.builder()
                .postId(postId)
                .parentCommentId(request.getParentCommentId())
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .depthLevel(depthLevel)
                .createdAt(System.currentTimeMillis())
                .updatedAt(System.currentTimeMillis())
                .build();

        Comment savedComment = commentRepository.save(comment);
        log.info("Comment created successfully with ID: {}", savedComment.getId());

        // Step 5: UPDATE REDIS - Increment virality score and handle notifications
        viralifityService.incrementCommentVirality(postId, request.getAuthorType());
        notificationService.handleCommentNotification(post, request.getAuthorId(), request.getAuthorType());

        return CommentDTO.CreateResponse.builder()
                .id(savedComment.getId())
                .postId(savedComment.getPostId())
                .parentCommentId(savedComment.getParentCommentId())
                .authorId(savedComment.getAuthorId())
                .authorType(savedComment.getAuthorType())
                .content(savedComment.getContent())
                .depthLevel(savedComment.getDepthLevel())
                .createdAt(savedComment.getCreatedAt())
                .build();
    }

    /**
     * CRITICAL CONCURRENCY METHOD
     * 
     * Why Redis INCR is atomic and prevents race conditions:
     * 
     * Redis operates as a single-threaded server. When INCR is called:
     * 1. Redis reads the current value from memory
     * 2. Increments it by 1
     * 3. Writes back the new value
     * 4. Returns the new value to client
     * 
     * These steps are GUARANTEED to be atomic - no other command can execute in between.
     * This is enforced at the Redis server level, not the client level.
     * 
     * Traditional approach FAILS:
     * Thread 1: read(count) → 99
     * Thread 2: read(count) → 99
     * Thread 1: write(count + 1) → 100 ✓
     * Thread 2: write(count + 1) → 100 ✓ WRONG! Should be 101 and rejected
     * 
     * With Redis INCR - NEVER FAILS:
     * Thread 1: INCR → returns 100 ✓
     * Thread 2: INCR → returns 101, rejected with 429
     * 
     * Even with 200 concurrent requests, Redis ensures EXACTLY one wins at 100.
     * Request 101+ are guaranteed to see the count >= 100 BEFORE their INCR.
     */
    private void validateAndIncrementBotCommentCount(Long postId) {
        String botCountKey = RedisKeys.getPostBotCommentCount(postId);

        // Redis INCR returns the value AFTER incrementing
        Long newCount = redisTemplate.opsForValue().increment(botCountKey);
        log.debug("Bot comment count for post {}: {}", postId, newCount);

        // If we hit the limit, ROLLBACK the increment and reject with 429
        if (newCount > AppConstants.MAX_BOT_REPLIES_PER_POST) {
            // Rollback: decrement to restore previous state
            redisTemplate.opsForValue().decrement(botCountKey);
            log.warn("Bot comment limit exceeded for post {}. Current attempt would be: {}", postId, newCount);
            throw new ConcurrencyLimitExceededException(
                    String.format("Post has reached maximum bot replies limit (%d). Status: 429 Too Many Requests",
                            AppConstants.MAX_BOT_REPLIES_PER_POST));
        }
    }
}
