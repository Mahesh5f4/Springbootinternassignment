package com.assignment.service;

import com.assignment.constant.AppConstants;
import com.assignment.constant.AuthorType;
import com.assignment.constant.RedisKeys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ViralifityService {
    private final RedisTemplate<String, String> redisTemplate;

    public ViralifityService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Long getViralifityScore(Long postId) {
        String key = RedisKeys.getPostViralifityScore(postId);
        String score = redisTemplate.opsForValue().get(key);
        return score != null ? Long.parseLong(score) : 0L;
    }

    public Long incrementCommentVirality(Long postId, AuthorType authorType) {
        String key = RedisKeys.getPostViralifityScore(postId);
        long scoreIncrease = AuthorType.BOT.equals(authorType)
                ? AppConstants.BOT_REPLY_SCORE
                : AppConstants.HUMAN_COMMENT_SCORE;

        Long newScore = redisTemplate.opsForValue().increment(key, scoreIncrease);
        log.debug("Virality score updated for post {}. New score: {}", postId, newScore);
        return newScore;
    }

    public Long incrementLikeVirality(Long postId) {
        String key = RedisKeys.getPostViralifityScore(postId);
        Long newScore = redisTemplate.opsForValue().increment(key, AppConstants.HUMAN_LIKE_SCORE);
        log.debug("Virality score updated for post {} due to like. New score: {}", postId, newScore);
        return newScore;
    }
}
