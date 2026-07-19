package com.somirk.platform.shared.context;

import java.util.Optional;
import java.util.UUID;

/** 请求级租户上下文通过显式 Scope 清理，避免线程复用时发生跨租户污染。 */
public final class TenantContext {
    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static Optional<UUID> currentTenantId() {
        return Optional.ofNullable(CURRENT.get());
    }

    /** 请求过滤器必须使用 try-with-resources，确保异常路径同样清理上下文。 */
    public static Scope bind(UUID tenantId) {
        CURRENT.set(tenantId);
        return CURRENT::remove;
    }

    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
