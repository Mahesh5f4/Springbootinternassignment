package com.assignment.constant;

public class AppConstants {
    public static final int MAX_BOT_REPLIES_PER_POST = 100;
    public static final int MAX_COMMENT_DEPTH = 20;
    public static final int COOLDOWN_MINUTES = 10;
    public static final int NOTIFICATION_THROTTLE_MINUTES = 15;
    
    // Virality scores
    public static final long BOT_REPLY_SCORE = 1L;
    public static final long HUMAN_LIKE_SCORE = 20L;
    public static final long HUMAN_COMMENT_SCORE = 50L;

    private AppConstants() {
        throw new AssertionError("Cannot instantiate constants class");
    }
}
