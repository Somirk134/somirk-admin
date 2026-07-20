package com.somirk.platform.core.monitor.model;

public record CacheStatsView(
        long usedMemory,
        long maxMemory,
        long ops,
        double hitRate,
        int connectedClients) {
}
