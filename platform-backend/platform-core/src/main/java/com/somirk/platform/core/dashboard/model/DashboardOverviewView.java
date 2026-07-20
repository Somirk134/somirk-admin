package com.somirk.platform.core.dashboard.model;

import java.util.List;

public record DashboardOverviewView(
        DashboardStatsView stats,
        DashboardSystemInfoView system,
        List<DashboardChangelogView> changelog) {
}
