package com.somirk.platform.core.monitor.model;

import java.util.List;

public record JobLogStatisticsView(
        long totalCount,
        long successCount,
        long failCount,
        List<JobLogDailyStatView> dailyStats) {
}
