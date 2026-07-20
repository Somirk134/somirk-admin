package com.somirk.platform.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 本地脏库常见：某次迁移失败后 Flyway 永久卡住。
 * 启动时先 repair 再 migrate，配合幂等 SQL 可自愈。
 */
@Configuration
public class FlywayRepairConfiguration {
    @Bean
    FlywayMigrationStrategy flywayMigrationStrategy() {
        return (Flyway flyway) -> {
            flyway.repair();
            flyway.migrate();
        };
    }
}
