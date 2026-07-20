package com.somirk.platform.core.monitor.model;

public record ServerDiskInfoView(
        String path,
        String total,
        String free,
        String usable,
        String usedPercent) {
}
