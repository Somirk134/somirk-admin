package com.somirk.platform.core.monitor.model;

public record ServerManagerView(
        String id,
        String name,
        String host,
        int port,
        String username,
        int authType,
        String description,
        int status,
        int sort,
        String lastConnectTime,
        String createdAt) {
}
