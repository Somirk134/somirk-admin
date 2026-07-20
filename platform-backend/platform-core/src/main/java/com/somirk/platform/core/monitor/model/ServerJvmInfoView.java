package com.somirk.platform.core.monitor.model;

public record ServerJvmInfoView(
        String name,
        String version,
        String startTime,
        String uptime) {
}
