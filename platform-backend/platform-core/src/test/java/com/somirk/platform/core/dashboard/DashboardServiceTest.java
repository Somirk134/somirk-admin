package com.somirk.platform.core.dashboard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock
    private JdbcTemplate jdbcTemplate;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService(jdbcTemplate);
    }

    @Test
    void statsReturnsDashboardCounts() {
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM sys_user"), eq(Integer.class))).thenReturn(4);
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM sys_role"), eq(Integer.class))).thenReturn(2);
        when(jdbcTemplate.queryForObject(
                        eq("SELECT COUNT(*) FROM sys_navigation WHERE type = 'ROUTE' AND visible = 1"),
                        eq(Integer.class)))
                .thenReturn(17);
        when(jdbcTemplate.queryForObject(eq("SELECT COUNT(*) FROM sys_permission"), eq(Integer.class)))
                .thenReturn(60);

        var stats = dashboardService.stats();

        assertEquals(4, stats.userCount());
        assertEquals(2, stats.roleCount());
        assertEquals(17, stats.menuCount());
        assertEquals(60, stats.permissionCount());
    }
}
