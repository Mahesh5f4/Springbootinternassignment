package com.assignment.scheduler;

import com.assignment.constant.RedisKeys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Slf4j
@Component
@EnableScheduling
public class NotificationScheduler {
    private final RedisTemplate<String, String> redisTemplate;

    public NotificationScheduler(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * CRON SWEEPER - Runs every 5 minutes
     * 
     * Logic:
     * 1. Scan pending_notif_users set
     * 2. For each user, fetch all pending notifications from their list
     * 3. Count interactions  
     * 4. Summarize: "Summarized Push Notification: Bot X and [N] others interacted with your posts."
     * 5. Clear the user's pending notification list
     * 6. Remove user from pending set
     */
    @Scheduled(fixedDelay = 300000) // 5 minutes = 300000 milliseconds
    public void processPendingNotifications() {
        log.debug("Notification sweeper job started");

        try {
            Set<String> pendingUsers = redisTemplate.opsForSet().members(RedisKeys.PENDING_NOTIFICATION_USERS);

            if (pendingUsers == null || pendingUsers.isEmpty()) {
                log.debug("No pending notifications to process");
                return;
            }

            for (String userIdStr : pendingUsers) {
                try {
                    Long userId = Long.parseLong(userIdStr);
                    processPendingNotificationsForUser(userId);
                } catch (NumberFormatException e) {
                    log.error("Invalid user ID in pending set: {}", userIdStr);
                }
            }

            log.debug("Notification sweeper job completed");
        } catch (Exception e) {
            log.error("Error processing pending notifications", e);
        }
    }

    private void processPendingNotificationsForUser(Long userId) {
        String pendingKey = RedisKeys.getUserPendingNotifications(userId);

        // Fetch all pending notifications
        Long pendingCount = redisTemplate.opsForList().size(pendingKey);

        if (pendingCount == null || pendingCount == 0) {
            // No pending notifications for this user
            redisTemplate.opsForSet().remove(RedisKeys.PENDING_NOTIFICATION_USERS, userId.toString());
            return;
        }

        // Summarize pending interactions
        long interactionCount = pendingCount;
        log.info("Summarized Push Notification: Bot X and [{}] others interacted with your posts.", 
                interactionCount);

        // Clear the pending notifications list for this user
        redisTemplate.delete(pendingKey);
        log.debug("Cleared pending notifications for user {}", userId);

        // Remove user from pending users set
        redisTemplate.opsForSet().remove(RedisKeys.PENDING_NOTIFICATION_USERS, userId.toString());
        log.debug("Removed user {} from pending users set", userId);
    }
}
