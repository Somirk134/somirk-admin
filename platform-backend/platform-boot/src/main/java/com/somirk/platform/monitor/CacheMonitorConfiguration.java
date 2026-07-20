package com.somirk.platform.monitor;

import com.somirk.platform.core.monitor.model.CacheStatsView;
import com.somirk.platform.core.monitor.model.CacheValueDetailView;
import com.somirk.platform.core.monitor.service.CacheMonitorService;
import com.somirk.platform.core.monitor.service.FallbackCacheMonitorService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.DataType;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

@Configuration
public class CacheMonitorConfiguration {
    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    CacheMonitorService redisCacheMonitorService(StringRedisTemplate redisTemplate) {
        return new RedisCacheMonitorService(redisTemplate);
    }

    @Bean
    @ConditionalOnMissingBean(CacheMonitorService.class)
    CacheMonitorService fallbackCacheMonitorService() {
        return new FallbackCacheMonitorService();
    }
}

class RedisCacheMonitorService implements CacheMonitorService {
    private final StringRedisTemplate redisTemplate;

    RedisCacheMonitorService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public CacheStatsView stats() {
        var factory = redisTemplate.getConnectionFactory();
        if (factory == null) {
            return new CacheStatsView(0, 256, 0, 0, 0);
        }
        try (var connection = factory.getConnection()) {
            var info = connection.serverCommands().info();
            if (info == null) {
                info = new Properties();
            }
            long usedMemory = parseLong(info.getProperty("used_memory"), 0);
            long maxMemory = parseLong(info.getProperty("maxmemory"), 0);
            if (maxMemory <= 0) {
                maxMemory = Math.max(usedMemory, 256L * 1024L * 1024L);
            }
            long ops = parseLong(info.getProperty("instantaneous_ops_per_sec"), 0);
            long hits = parseLong(info.getProperty("keyspace_hits"), 0);
            long misses = parseLong(info.getProperty("keyspace_misses"), 0);
            double hitRate = (hits + misses) <= 0 ? 0 : (double) hits / (double) (hits + misses);
            int clients = (int) parseLong(info.getProperty("connected_clients"), 0);
            return new CacheStatsView(
                    bytesToMb(usedMemory),
                    bytesToMb(maxMemory),
                    ops,
                    Math.round(hitRate * 1000.0) / 1000.0,
                    clients);
        }
    }

    @Override
    public List<String> keys(String pattern) {
        var redisPattern = (pattern == null || pattern.isBlank()) ? "*" : pattern;
        var keys = redisTemplate.keys(redisPattern);
        if (keys == null || keys.isEmpty()) {
            return List.of();
        }
        var list = new ArrayList<>(keys);
        Collections.sort(list);
        if (list.size() > 200) {
            return list.subList(0, 200);
        }
        return list;
    }

    @Override
    public CacheValueDetailView value(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("缓存键不能为空");
        }
        Boolean exists = redisTemplate.hasKey(key);
        if (exists == null || !exists) {
            throw new IllegalArgumentException("缓存键不存在");
        }
        DataType type = redisTemplate.type(key);
        String typeName = type == null ? "none" : type.code();
        String value = readValue(key, type);
        Long expire = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        long ttl = expire == null ? -2 : expire;
        return new CacheValueDetailView(typeName, value, ttl);
    }

    @Override
    public void delete(String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        redisTemplate.delete(key);
    }

    private String readValue(String key, DataType type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case STRING -> {
                var v = redisTemplate.opsForValue().get(key);
                yield v == null ? "" : v;
            }
            case HASH -> String.valueOf(redisTemplate.opsForHash().entries(key));
            case LIST -> String.valueOf(redisTemplate.opsForList().range(key, 0, 99));
            case SET -> String.valueOf(redisTemplate.opsForSet().members(key));
            case ZSET -> String.valueOf(redisTemplate.opsForZSet().range(key, 0, 99));
            default -> "";
        };
    }

    private long parseLong(String value, long fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private long bytesToMb(long bytes) {
        return Math.max(0, bytes / (1024L * 1024L));
    }
}
