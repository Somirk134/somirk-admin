package com.somirk.platform.core.dashboard.model;

public record DashboardStatsView(
        int userCount,
        int roleCount,
        int menuCount,
        int permissionCount) {
}
