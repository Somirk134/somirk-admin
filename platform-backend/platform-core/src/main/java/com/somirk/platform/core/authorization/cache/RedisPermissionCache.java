package com.somirk.platform.core.authorization.cache;

import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Redis 权限缓存预留实现。
 * 启用方式：{@code somirk.authorization.cache=redis}
 */
@Component
@ConditionalOnProperty(name = "somirk.authorization.cache", havingValue = "redis")
public class RedisPermissionCache implements PermissionCache {
    @Override
    public Optional<List<PermissionGrant>> get(PermissionSubject subject) {
        throw new UnsupportedOperationException("Redis 权限缓存尚未实现，请使用 somirk.authorization.cache=memory");
    }

    @Override
    public void put(PermissionSubject subject, List<PermissionGrant> grants) {
        throw new UnsupportedOperationException("Redis 权限缓存尚未实现");
    }

    @Override
    public void evict(PermissionSubject subject) {
        throw new UnsupportedOperationException("Redis 权限缓存尚未实现");
    }

    @Override
    public void evictByUser(UUID userId) {
        throw new UnsupportedOperationException("Redis 权限缓存尚未实现");
    }

    @Override
    public void evictByTenant(UUID tenantId) {
        throw new UnsupportedOperationException("Redis 权限缓存尚未实现");
    }

    @Override
    public void clear() {
        throw new UnsupportedOperationException("Redis 权限缓存尚未实现");
    }
}
