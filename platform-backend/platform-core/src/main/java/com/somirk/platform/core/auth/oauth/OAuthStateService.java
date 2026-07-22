package com.somirk.platform.core.auth.oauth;

import com.somirk.platform.shared.api.ApiExceptions;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OAuthStateService {
    private static final String KEY_PREFIX = "somirk:oauth:state:";
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;
    private final ConcurrentHashMap<String, ExpiringEntry> memoryStore = new ConcurrentHashMap<>();

    public OAuthStateService(ObjectProvider<StringRedisTemplate> redisTemplateProvider) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
    }

    public String createState(String redirectUri) {
        var state = UUID.randomUUID().toString();
        store(state, redirectUri == null ? "" : redirectUri);
        return state;
    }

    public String consumeRedirectUri(String state) {
        if (state == null || state.isBlank()) {
            throw ApiExceptions.badRequest("无效的 OAuth state");
        }
        var redirectUri = load(state);
        delete(state);
        if (redirectUri == null) {
            throw ApiExceptions.badRequest("OAuth state 已过期或无效");
        }
        return redirectUri;
    }

    private void store(String state, String redirectUri) {
        if (redisTemplate != null) {
            redisTemplate.opsForValue().set(KEY_PREFIX + state, redirectUri, TTL);
            return;
        }
        memoryStore.put(state, new ExpiringEntry(redirectUri, Instant.now().plus(TTL)));
    }

    private String load(String state) {
        if (redisTemplate != null) {
            return redisTemplate.opsForValue().get(KEY_PREFIX + state);
        }
        var entry = memoryStore.get(state);
        if (entry == null) {
            return null;
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            memoryStore.remove(state);
            return null;
        }
        return entry.value();
    }

    private void delete(String state) {
        if (redisTemplate != null) {
            redisTemplate.delete(KEY_PREFIX + state);
            return;
        }
        memoryStore.remove(state);
    }

    private record ExpiringEntry(String value, Instant expiresAt) {
    }
}
