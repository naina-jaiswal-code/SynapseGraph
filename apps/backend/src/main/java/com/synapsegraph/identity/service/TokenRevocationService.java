package com.synapsegraph.identity.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class TokenRevocationService {

    private static final Logger log = LoggerFactory.getLogger(TokenRevocationService.class);
    private static final String REVOKED_PREFIX = "revoked:";
    private static final String REVOKED_FAMILY_PREFIX = "revoked:family:";
    private static final Duration MAX_REFRESH_TOKEN_LIFETIME = Duration.ofDays(7);

    private final StringRedisTemplate stringRedisTemplate;

    public TokenRevocationService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public void revokeToken(String token, Duration remainingLifetime) {
        String hash = sha256(token);
        String key = REVOKED_PREFIX + hash;
        stringRedisTemplate.opsForValue().set(key, "1", remainingLifetime.toMillis(), TimeUnit.MILLISECONDS);
        log.debug("Token revoked with TTL {}ms", remainingLifetime.toMillis());
    }

    public boolean isTokenRevoked(String token) {
        String hash = sha256(token);
        String key = REVOKED_PREFIX + hash;
        Boolean exists = stringRedisTemplate.hasKey(key);
        return Boolean.TRUE.equals(exists);
    }

    public void revokeTokenFamily(UUID userId) {
        String key = REVOKED_FAMILY_PREFIX + userId;
        stringRedisTemplate.opsForValue().set(key, "1", MAX_REFRESH_TOKEN_LIFETIME.toMillis(), TimeUnit.MILLISECONDS);
        log.debug("Revoked token family for user {}", userId);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
