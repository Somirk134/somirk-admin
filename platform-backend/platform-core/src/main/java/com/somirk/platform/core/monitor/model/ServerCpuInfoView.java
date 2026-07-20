package com.somirk.platform.core.monitor.model;

public record ServerCpuInfoView(
        String name,
        String arch,
        int availableProcessors,
        double systemLoadAverage) {
}
