package com.somirk.platform.core.monitor.model;

public record ServerMemoryInfoView(
        String heapInit,
        String heapUsed,
        String heapMax,
        String nonHeapUsed) {
}
