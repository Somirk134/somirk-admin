package com.somirk.platform.core.configgroup.runtime;

import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.Set;

@Service
public class ConfigCacheService {
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final ObjectMapper objectMapper;
    private final SysConfigGroupMapper configGroupMapper;

    public ConfigCacheService(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectMapper objectMapper,
            SysConfigGroupMapper configGroupMapper) {
        this.redisTemplateProvider = redisTemplateProvider;
        this.objectMapper = objectMapper;
        this.configGroupMapper = configGroupMapper;
    }

    public Optional<String> getCached(String code) {
        var redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(redis.opsForValue().get(ConfigCacheKeys.key(code)));
    }

    public void put(String code, String json) {
        var redis = redisTemplateProvider.getIfAvailable();
        if (redis == null || json == null) {
            return;
        }
        redis.opsForValue().set(ConfigCacheKeys.key(code), json);
    }

    public void evict(String code) {
        var redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return;
        }
        redis.delete(ConfigCacheKeys.key(code));
    }

    public void evictAll() {
        var redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return;
        }
        Set<String> keys = redis.keys(ConfigCacheKeys.PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
        }
    }

    public void publishRefresh(String code) {
        var redis = redisTemplateProvider.getIfAvailable();
        if (redis == null) {
            return;
        }
        redis.convertAndSend(ConfigCacheKeys.CHANNEL, code);
    }

    public String loadFresh(String code) {
        var row = configGroupMapper.selectOneById(code);
        if (row == null || row.getConfigValue() == null) {
            return null;
        }
        put(code, row.getConfigValue());
        return row.getConfigValue();
    }
}
