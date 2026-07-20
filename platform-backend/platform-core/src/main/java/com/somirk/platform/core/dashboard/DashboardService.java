package com.somirk.platform.core.dashboard;

import com.somirk.platform.core.dashboard.model.DashboardStatsView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    private final JdbcTemplate jdbcTemplate;

    public DashboardService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public DashboardStatsView stats() {
        var userCount = count("SELECT COUNT(*) FROM sys_user");
        var roleCount = count("SELECT COUNT(*) FROM sys_role");
        var menuCount = count("SELECT COUNT(*) FROM sys_navigation WHERE type = 'ROUTE' AND visible = 1");
        var permissionCount = count("SELECT COUNT(*) FROM sys_permission");
        return new DashboardStatsView(userCount, roleCount, menuCount, permissionCount);
    }

    private int count(String sql) {
        var value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }
}
