package com.assignment.service;

import com.assignment.constant.AppConstants;
import com.assignment.constant.AuthorType;
import com.assignment.constant.RedisKeys;
import com.assignment.entity.Post;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class NotificationService {
    private final RedisTemplate<String, String> redisTemplate;

    public NotificationService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void handleCommentNotification(Post post, Long commentAuthorId, AuthorType authorType) {
        if (!AuthorType.USER.equals(post.getAuthorType())) {
            return;
        }

        Long postAuthorId = post.getAuthorId();

        // For bot comments on user posts, check cooldown
        if (AuthorType.BOT.equals(authorType)) {
            // Cooldown cap: Check if this bot already commented on this user within 10 mins
            String cooldownKey = RedisKeys.getCooldownKey(commentAuthorId, postAuthorId);
            Boolean cooldownExists = redisTemplate.hasKey(cooldownKey);

            if (Boolean.TRUE.equals(cooldownExists)) {
                log.warn("Cooldown violation: Bot {} cannot interact with user {} yet", commentAuthorId, postAuthorId);
                return;
            }

            // Set cooldown key with 10-minute TTL
            redisTemplate.opsForValue().set(cooldownKey, "1", 
                    AppConstants.COOLDOWN_MINUTES, TimeUnit.MINUTES);
            log.debug("Cooldown set for bot {} and user {}", commentAuthorId, postAuthorId);
        }

        // Handle throttling
        throttleNotification(postAuthorId);
    }

    public void handleLikeNotification(Post post, Long likeUserId) {
        if (!AuthorType.USER.equals(post.getAuthorType())) {
            return;
        }

        Long postAuthorId = post.getAuthorId();
        throttleNotification(postAuthorId);
    }

    /**
     * NOTIFICATION THROTTLER LOGIC
     * 
     * Requirements:
     * - If user hasn't received notification in last 15 mins: Send push notification
     * - If user already received notification: Add to pending list
     * - Scheduler every 5 mins: Summarize and send pending notifications
     */
    private void throttleNotification(Long userId) {
        String throttleKey = RedisKeys.getUserNotificationThrottle(userId);

        // Check if throttle key exists (means notification sent in last 15 mins)
        Boolean throttleExists = redisTemplate.hasKey(throttleKey);

        if (Boolean.FALSE.equals(throttleExists)) {
            // No recent notification - send immediately
            log.info("Push Notification Sent to User");
            redisTemplate.opsForValue().set(throttleKey, "1", 
                    AppConstants.NOTIFICATION_THROTTLE_MINUTES, TimeUnit.MINUTES);
        } else {
            // Recent notification exists - add to pending list
            String pendingKey = RedisKeys.getUserPendingNotifications(userId);
            redisTemplate.opsForList().rightPush(pendingKey, System.currentTimeMillis() + "");
            
            // Add user to pending set for scheduler
            redisTemplate.opsForSet().add(RedisKeys.PENDING_NOTIFICATION_USERS, userId.toString());
            log.debug("Notification queued for user {}. Added to pending list.", userId);
        }
    }
}
