package com.somirk.platform.core.authorization.cache;

import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.model.PermissionSubject;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnProperty(name = "somirk.authorization.cache", havingValue = "memory", matchIfMissing = true)
public class InMemoryPermissionCache implements PermissionCache {
    private final Map<PermissionSubject, List<PermissionGrant>> store = new ConcurrentHashMap<>();

    @Override
    public Optional<List<PermissionGrant>> get(PermissionSubject subject) {
        return Optional.ofNullable(store.get(subject));
    }

    @Override
    public void put(PermissionSubject subject, List<PermissionGrant> grants) {
        store.put(subject, List.copyOf(grants));
    }

    @Override
    public void evict(PermissionSubject subject) {
        store.remove(subject);
    }

    @Override
    public void evictByUser(UUID userId) {
        store.keySet().removeIf(key -> key.userId().equals(userId));
    }

    @Override
    public void evictByTenant(UUID tenantId) {
        store.keySet().removeIf(key -> key.tenantId().equals(tenantId));
    }

    @Override
    public void clear() {
        store.clear();
    }
}
