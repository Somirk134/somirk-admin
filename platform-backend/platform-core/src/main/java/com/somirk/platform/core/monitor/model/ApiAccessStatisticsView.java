package com.somirk.platform.core.monitor.model;

import java.util.List;
import java.util.Map;

public record ApiAccessStatisticsView(
        long totalCount,
        long successCount,
        long failCount,
        Map<String, ApiAccessDailyBucketView> dailyStats,
        List<ApiAccessTopPathView> topPaths,
        Map<String, Long> methodCount) {
}
