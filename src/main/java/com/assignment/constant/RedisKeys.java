package com.assignment.constant;

public class RedisKeys {
    public static final String POST_VIRALITY_SCORE = "post:{0}:virality_score";
    public static final String POST_BOT_COMMENT_COUNT = "post:{0}:bot_count";
    public static final String COOLDOWN_PREFIX = "cooldown:bot_{0}:human_{1}";
    public static final String USER_NOTIFICATION_THROTTLE = "notif_throttle:user_{0}";
    public static final String USER_PENDING_NOTIFICATIONS = "user:{0}:pending_notifs";
    public static final String PENDING_NOTIFICATION_USERS = "pending_notif_users";

    private RedisKeys() {
        throw new AssertionError("Cannot instantiate constants class");
    }

    public static String getPostViralifityScore(Long postId) {
        return POST_VIRALITY_SCORE.replace("{0}", postId.toString());
    }

    public static String getPostBotCommentCount(Long postId) {
        return POST_BOT_COMMENT_COUNT.replace("{0}", postId.toString());
    }

    public static String getCooldownKey(Long botId, Long humanId) {
        return COOLDOWN_PREFIX.replace("{0}", botId.toString()).replace("{1}", humanId.toString());
    }

    public static String getUserNotificationThrottle(Long userId) {
        return USER_NOTIFICATION_THROTTLE.replace("{0}", userId.toString());
    }

    public static String getUserPendingNotifications(Long userId) {
        return USER_PENDING_NOTIFICATIONS.replace("{0}", userId.toString());
    }
}
