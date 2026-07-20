package com.somirk.platform.core.monitor.model;

/**
 * 字段名与前端 JobLogStatistics.dailyStats 对齐，使用下划线命名。
 */
@SuppressWarnings("checkstyle:MemberName")
public record JobLogDailyStatView(String exec_date, long success_count, long fail_count) {
}
