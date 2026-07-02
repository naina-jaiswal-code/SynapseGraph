package com.synapsegraph.identity.service;

import com.synapsegraph.common.exception.BusinessException;
import com.synapsegraph.common.exception.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimitService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);
    private static final String RATE_LIMIT_PREFIX = "rate_limit:";

    private final StringRedisTemplate stringRedisTemplate;

    public RateLimitService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public boolean isRateLimited(String key, int maxAttempts, Duration window) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        Long count = stringRedisTemplate.opsForValue().increment(redisKey);
        if (count == null) {
            count = 1L;
        }
        if (count == 1L) {
            stringRedisTemplate.expire(redisKey, window);
        }
        log.debug("Rate limit check for {}: {}/{}", redisKey, count, maxAttempts);
        return count > maxAttempts;
    }

    public void checkRateLimit(String category, String identifier, int maxAttempts, Duration window) {
        String key = category + ":" + identifier;
        if (isRateLimited(key, maxAttempts, window)) {
            log.warn("Rate limit exceeded for {}:{}", category, identifier);
            throw new BusinessException(ErrorCode.RATE_LIMIT_EXCEEDED, "Too many requests. Please try again later.");
        }
    }
}
