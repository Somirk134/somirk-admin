package com.somirk.platform.core.authorization.cache;

import com.somirk.platform.shared.api.ApiExceptions;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "somirk.authorization.cache", havingValue = "redis")
@ConditionalOnBean(StringRedisTemplate.class)
public class RedisPermissionCache implements PermissionCache {
    private static final String KEY_PREFIX = "somirk:permission:";
    private static final Duration TTL = Duration.ofHours(24);
    private static final TypeReference<List<PermissionGrant>> GRANT_LIST = new TypeReference<>() {
    };

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisPermissionCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<List<PermissionGrant>> get(PermissionSubject subject) {
        var json = redisTemplate.opsForValue().get(key(subject));
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, GRANT_LIST));
        } catch (Exception ex) {
            redisTemplate.delete(key(subject));
            return Optional.empty();
        }
    }

    @Override
    public void put(PermissionSubject subject, List<PermissionGrant> grants) {
        try {
            var json = objectMapper.writeValueAsString(grants);
            redisTemplate.opsForValue().set(key(subject), json, TTL);
        } catch (Exception ex) {
            throw ApiExceptions.conflict("权限缓存写入失败：" + ex.getMessage(), ex);
        }
    }

    @Override
    public void evict(PermissionSubject subject) {
        redisTemplate.delete(key(subject));
    }

    @Override
    public void evictByUser(UUID userId) {
        redisTemplate.delete(key(new PermissionSubject(userId)));
    }

    @Override
    public void clear() {
        Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    private static String key(PermissionSubject subject) {
        return KEY_PREFIX + subject.userId();
    }
}
