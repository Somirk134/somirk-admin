package com.somirk.platform.core.system.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Flyway 中途失败时，补齐监控日志扩展列（幂等）。
 */
@Component
public class MonitorLogSchemaPatch implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;

    public MonitorLogSchemaPatch(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        addColumnIfMissing("sys_oper_log", "business_type", "INT NOT NULL DEFAULT 0");
        addColumnIfMissing("sys_oper_log", "java_method", "VARCHAR(512) NULL");
        addColumnIfMissing("sys_oper_log", "oper_param", "TEXT NULL");
        addColumnIfMissing("sys_oper_log", "json_result", "TEXT NULL");
        addColumnIfMissing("sys_login_log", "login_location", "VARCHAR(128) NULL");
        addColumnIfMissing("sys_login_log", "browser", "VARCHAR(64) NULL");
        addColumnIfMissing("sys_login_log", "os", "VARCHAR(64) NULL");
    }

    private void addColumnIfMissing(String table, String column, String definition) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?
                """,
                Integer.class,
                table,
                column);
        if (count != null && count == 0) {
            jdbcTemplate.execute("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
        }
    }
}
