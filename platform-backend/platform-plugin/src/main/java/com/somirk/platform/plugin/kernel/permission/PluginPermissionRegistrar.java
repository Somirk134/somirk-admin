package com.somirk.platform.plugin.kernel.permission;

import com.somirk.platform.plugin.kernel.model.PluginPermissionDeclaration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class PluginPermissionRegistrar {
    private final JdbcTemplate jdbcTemplate;

    public PluginPermissionRegistrar(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void register(String pluginId, List<PluginPermissionDeclaration> permissions) {
        for (var permission : permissions) {
            jdbcTemplate.update("""
                    INSERT INTO sys_permission(id, code, name, source, type)
                    VALUES (?, ?, ?, ?, ?)
                    ON CONFLICT (code) DO UPDATE
                    SET name = EXCLUDED.name,
                        source = EXCLUDED.source,
                        type = EXCLUDED.type
                    """,
                    UUID.randomUUID(),
                    permission.code(),
                    permission.name(),
                    "plugin:" + pluginId,
                    permission.type());
            jdbcTemplate.update("""
                    INSERT INTO sys_role_permission(role_id, permission_id)
                    SELECT r.id, p.id
                    FROM sys_role r
                    JOIN sys_permission p ON p.code = ?
                    WHERE r.built_in = TRUE
                      AND NOT EXISTS (
                        SELECT 1 FROM sys_role_permission rp
                        WHERE rp.role_id = r.id AND rp.permission_id = p.id
                      )
                    """,
                    permission.code());
        }
    }
}
