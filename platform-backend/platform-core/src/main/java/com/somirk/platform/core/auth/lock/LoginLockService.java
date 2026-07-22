package com.somirk.platform.core.auth.lock;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.auth.support.AuthConfigSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class LoginLockService {
    private static final String KEY_PREFIX = "somirk:login:fail:";

    private final AuthConfigSupport authConfigSupport;
    private final StringRedisTemplate redisTemplate;
    private final ConcurrentHashMap<String, FailEntry> memoryStore = new ConcurrentHashMap<>();

    public LoginLockService(
            AuthConfigSupport authConfigSupport,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.authConfigSupport = authConfigSupport;
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
    }

    public void assertNotLocked(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        var config = authConfigSupport.loginConfig();
        var count = currentFailureCount(username.trim());
        if (count >= config.maxRetryCount()) {
            var remainingMinutes = remainingLockMinutes(username.trim(), config.lockTime());
            throw ApiExceptions.conflict("账号已锁定，请" + remainingMinutes + "分钟后再试");
        }
    }

    public void onFailure(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        var normalized = username.trim();
        var lockMinutes = authConfigSupport.loginConfig().lockTime();
        if (redisTemplate != null) {
            var key = KEY_PREFIX + normalized;
            var count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofMinutes(lockMinutes));
            }
            return;
        }
        memoryStore.compute(normalized, (key, existing) -> {
            if (existing != null && Instant.now().isBefore(existing.expiresAt())) {
                return new FailEntry(existing.count() + 1, existing.expiresAt());
            }
            return new FailEntry(1, Instant.now().plus(Duration.ofMinutes(lockMinutes)));
        });
    }

    public void onSuccess(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        var normalized = username.trim();
        if (redisTemplate != null) {
            redisTemplate.delete(KEY_PREFIX + normalized);
            return;
        }
        memoryStore.remove(normalized);
    }

    private int currentFailureCount(String username) {
        if (redisTemplate != null) {
            var value = redisTemplate.opsForValue().get(KEY_PREFIX + username);
            if (value == null || value.isBlank()) {
                return 0;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        var entry = memoryStore.get(username);
        if (entry == null || Instant.now().isAfter(entry.expiresAt())) {
            memoryStore.remove(username);
            return 0;
        }
        return entry.count();
    }

    private long remainingLockMinutes(String username, int lockTimeMinutes) {
        if (redisTemplate != null) {
            var ttlSeconds = redisTemplate.getExpire(KEY_PREFIX + username, TimeUnit.SECONDS);
            if (ttlSeconds == null || ttlSeconds <= 0) {
                return Math.max(1, lockTimeMinutes);
            }
            return Math.max(1, (ttlSeconds + 59) / 60);
        }
        var entry = memoryStore.get(username);
        if (entry == null) {
            return Math.max(1, lockTimeMinutes);
        }
        var remainingSeconds = Duration.between(Instant.now(), entry.expiresAt()).getSeconds();
        if (remainingSeconds <= 0) {
            return 1;
        }
        return Math.max(1, (remainingSeconds + 59) / 60);
    }

    private record FailEntry(int count, Instant expiresAt) {
    }
}
