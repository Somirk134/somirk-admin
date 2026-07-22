package com.somirk.platform.core.monitor.service;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.monitor.model.CacheStatsView;
import com.somirk.platform.core.monitor.model.CacheValueDetailView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Redis 不可用时的降级实现，结构与前端 seed 对齐。
 */
public class FallbackCacheMonitorService implements CacheMonitorService {
    private final Map<String, CacheValueDetailView> values = new LinkedHashMap<>();

    public FallbackCacheMonitorService() {
        values.put("somirk:session:admin",
                new CacheValueDetailView("hash", "{\"userId\":1,\"username\":\"admin\",\"roles\":[\"admin\"]}", 82800));
        values.put("somirk:session:demo",
                new CacheValueDetailView("hash", "{\"userId\":2,\"username\":\"demo\",\"roles\":[\"demo\"]}", 75600));
        values.put("somirk:config:system",
                new CacheValueDetailView("string", "{\"siteName\":\"Somirk Admin\",\"version\":\"1.0.0\"}", -1));
        values.put("somirk:dict:sys_status",
                new CacheValueDetailView("list", "[{\"label\":\"正常\",\"value\":\"0\"},{\"label\":\"停用\",\"value\":\"1\"}]", 43200));
        values.put("somirk:captcha:abc123", new CacheValueDetailView("string", "\"8K3F\"", 120));
        values.put("somirk:rate:127.0.0.1", new CacheValueDetailView("string", "\"12\"", 60));
    }

    @Override
    public CacheStatsView stats() {
        return new CacheStatsView(128, 256, 120, 0.964, 12);
    }

    @Override
    public List<String> keys(String pattern) {
        var all = new ArrayList<>(values.keySet());
        if (pattern == null || pattern.isBlank() || "*".equals(pattern)) {
            return all;
        }
        var keyword = pattern.replace("*", "");
        if (keyword.isBlank()) {
            return all;
        }
        return all.stream().filter(key -> key.contains(keyword)).toList();
    }

    @Override
    public CacheValueDetailView value(String key) {
        var detail = values.get(key);
        if (detail == null) {
            throw ApiExceptions.notFound("缓存键不存在");
        }
        return detail;
    }

    @Override
    public void delete(String key) {
        values.remove(key);
    }
}
