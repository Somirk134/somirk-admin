package com.somirk.platform.core.dashboard.model;

import java.util.List;

public record DashboardChangelogView(
        String version,
        String date,
        String type,
        List<String> changes) {
}
