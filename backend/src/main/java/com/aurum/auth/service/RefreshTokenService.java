package com.aurum.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final Optional<StringRedisTemplate> redisTemplate;
    private final Map<String, RefreshTokenData> memoryFallback = new ConcurrentHashMap<>();

    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(7);

    public record RefreshTokenData(UUID tenantId, UUID userId, String userType) {}

    public String createRefreshToken(UUID tenantId, UUID userId, String userType) {
        String token = UUID.randomUUID().toString().replace("-", "");
        String payload = tenantId + ":" + userId + ":" + userType;

        try {
            if (redisTemplate.isPresent()) {
                redisTemplate.get().opsForValue().set("refresh:" + token, payload, REFRESH_TOKEN_TTL);
            } else {
                memoryFallback.put(token, new RefreshTokenData(tenantId, userId, userType));
            }
        } catch (Exception e) {
            log.warn("Redis unavailable, using memory fallback for refresh token: {}", e.getMessage());
            memoryFallback.put(token, new RefreshTokenData(tenantId, userId, userType));
        }

        return token;
    }

    public Optional<RefreshTokenData> consumeRefreshToken(String token) {
        try {
            if (redisTemplate.isPresent()) {
                String payload = redisTemplate.get().opsForValue().getAndDelete("refresh:" + token);
                if (payload != null) {
                    String[] parts = payload.split(":");
                    return Optional.of(new RefreshTokenData(
                            UUID.fromString(parts[0]),
                            UUID.fromString(parts[1]),
                            parts[2]
                    ));
                }
            }
        } catch (Exception e) {
            log.warn("Redis check failed, checking memory fallback: {}", e.getMessage());
        }

        RefreshTokenData data = memoryFallback.remove(token);
        return Optional.ofNullable(data);
    }

    public void revokeToken(String token) {
        try {
            redisTemplate.ifPresent(template -> template.delete("refresh:" + token));
        } catch (Exception ignored) {}
        memoryFallback.remove(token);
    }
}
