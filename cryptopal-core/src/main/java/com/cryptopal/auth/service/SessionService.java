package com.cryptopal.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final String SESSION_PREFIX = "session:";
    private static final Duration SESSION_TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;

    public String createSession(Long userId, String username) {
        String token = UUID.randomUUID().toString();
        String value = userId + ":" + username;
        redisTemplate.opsForValue().set(SESSION_PREFIX + token, value, SESSION_TTL);
        log.info("Session created for user: {} (ID: {})", username, userId);
        return token;
    }

    public Optional<Long> validateSession(String token) {
        String value = redisTemplate.opsForValue().get(SESSION_PREFIX + token);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            String userIdStr = value.split(":")[0];
            return Optional.of(Long.parseLong(userIdStr));
        } catch (Exception e) {
            log.error("Failed to parse session value: {}", value, e);
            return Optional.empty();
        }
    }

    public String getUsernameFromSession(String token) {
        String value = redisTemplate.opsForValue().get(SESSION_PREFIX + token);
        if (value == null || !value.contains(":")) {
            return null;
        }
        return value.split(":", 2)[1];
    }

    public void removeSession(String token) {
        redisTemplate.delete(SESSION_PREFIX + token);
        log.info("Session removed for token: {}...", token.substring(0, Math.min(8, token.length())));
    }
}
