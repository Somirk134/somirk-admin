package com.somirk.platform.plugin.kernel.persistence;

import com.somirk.platform.plugin.kernel.model.PluginStatus;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.List;

@Mapper
public interface PluginPersistenceMapper {
    @Select("""
            SELECT id, current_version AS version, state AS status, package_checksum AS packageChecksum,
                   installed_at AS installedAt, updated_at AS updatedAt
            FROM platform_plugin
            WHERE state <> 'UNINSTALLED'
            ORDER BY installed_at
            """)
    List<PluginRecord> findRecoverable();

    @Select("""
            SELECT package_path
            FROM platform_plugin_version
            WHERE plugin_id = #{pluginId}
            ORDER BY installed_at DESC
            LIMIT 1
            """)
    String findLatestPackagePath(@Param("pluginId") String pluginId);

    @Select("""
            SELECT manifest_json::text
            FROM platform_plugin_version
            WHERE plugin_id = #{pluginId}
            ORDER BY installed_at DESC
            LIMIT 1
            """)
    String findLatestManifestJson(@Param("pluginId") String pluginId);

    @Insert("""
            INSERT INTO platform_plugin(id, current_version, state, package_checksum, installed_at, updated_at)
            VALUES (#{id}, #{version}, #{status}, #{checksum}, NOW(), NOW())
            ON CONFLICT (id) DO UPDATE
            SET current_version = EXCLUDED.current_version,
                state = EXCLUDED.state,
                package_checksum = EXCLUDED.package_checksum,
                updated_at = NOW()
            """)
    void upsertPlugin(
            @Param("id") String id,
            @Param("version") String version,
            @Param("status") String status,
            @Param("checksum") String checksum);

    @Insert("""
            INSERT INTO platform_plugin_version(plugin_id, version, manifest_json, package_path, installed_at)
            VALUES (#{pluginId}, #{version}, CAST(#{manifestJson} AS JSONB), #{packagePath}, NOW())
            ON CONFLICT (plugin_id, version) DO UPDATE
            SET manifest_json = EXCLUDED.manifest_json,
                package_path = EXCLUDED.package_path,
                installed_at = NOW()
            """)
    void upsertVersion(
            @Param("pluginId") String pluginId,
            @Param("version") String version,
            @Param("manifestJson") String manifestJson,
            @Param("packagePath") String packagePath);

    @Update("UPDATE platform_plugin SET state = #{status}, updated_at = NOW() WHERE id = #{pluginId}")
    void updateStatus(@Param("pluginId") String pluginId, @Param("status") String status);

    @Select("""
            SELECT COUNT(1) FROM platform_plugin_migration
            WHERE plugin_id = #{pluginId} AND version = #{version} AND script = #{script}
            """)
    int countAppliedMigration(
            @Param("pluginId") String pluginId,
            @Param("version") String version,
            @Param("script") String script);

    @Insert("""
            INSERT INTO platform_plugin_migration(plugin_id, version, script, checksum)
            VALUES (#{pluginId}, #{version}, #{script}, #{checksum})
            """)
    void insertMigration(
            @Param("pluginId") String pluginId,
            @Param("version") String version,
            @Param("script") String script,
            @Param("checksum") String checksum);

    record PluginRecord(
            String id,
            String version,
            String status,
            String packageChecksum,
            Instant installedAt,
            Instant updatedAt) {
    }
}
