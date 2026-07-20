package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PlatformNavigationContributor implements NavigationContributor {
    public static final String SOURCE = "PLATFORM";

    private final JdbcTemplate jdbcTemplate;

    public PlatformNavigationContributor(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public String source() {
        return SOURCE;
    }

    @Override
    public List<NavigationItem> contribute() {
        return jdbcTemplate.query(
                """
                SELECT id, parent_id, name, path, icon, permission, type, sort, visible
                FROM sys_navigation
                WHERE visible = 1
                ORDER BY sort ASC, name ASC
                """,
                (rs, rowNum) -> NavigationItem.builder()
                        .id(rs.getString("id"))
                        .parentId(rs.getString("parent_id"))
                        .name(rs.getString("name"))
                        .path(rs.getString("path"))
                        .icon(rs.getString("icon"))
                        .permission(rs.getString("permission"))
                        .type(rs.getString("type"))
                        .sort(rs.getInt("sort"))
                        .visible(rs.getBoolean("visible"))
                        .source(SOURCE)
                        .children(List.of())
                        .build());
    }
}
