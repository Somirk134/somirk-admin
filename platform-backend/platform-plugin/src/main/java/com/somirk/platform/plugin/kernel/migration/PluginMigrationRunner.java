package com.somirk.platform.plugin.kernel.migration;

import com.somirk.platform.plugin.kernel.persistence.PluginPersistenceMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

@Component
public class PluginMigrationRunner {
    private final JdbcTemplate jdbcTemplate;
    private final PluginPersistenceMapper persistenceMapper;

    public PluginMigrationRunner(JdbcTemplate jdbcTemplate, PluginPersistenceMapper persistenceMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.persistenceMapper = persistenceMapper;
    }

    public void migrate(String pluginId, String version, Path packagePath, String migrationPath) throws IOException {
        if (migrationPath == null || migrationPath.isBlank()) {
            return;
        }
        var prefix = migrationPath.endsWith("/") ? migrationPath : migrationPath + "/";
        try (var jar = new JarFile(packagePath.toFile())) {
            var entries = jar.stream()
                    .map(JarEntry::getName)
                    .filter(name -> name.startsWith(prefix) && name.endsWith(".sql"))
                    .sorted()
                    .toList();
            for (var script : entries) {
                var sql = new String(jar.getInputStream(jar.getJarEntry(script)).readAllBytes(), StandardCharsets.UTF_8);
                var checksum = sha256(sql);
                if (persistenceMapper.countAppliedMigration(pluginId, version, script) > 0) {
                    continue;
                }
                jdbcTemplate.execute(sql);
                persistenceMapper.insertMigration(pluginId, version, script, checksum);
            }
        }
    }

    private String sha256(String value) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("无法计算迁移脚本摘要", exception);
        }
    }
}
