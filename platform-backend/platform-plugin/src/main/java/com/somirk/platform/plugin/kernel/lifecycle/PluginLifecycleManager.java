package com.somirk.platform.plugin.kernel.lifecycle;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.somirk.platform.plugin.api.PlatformContribution;
import com.somirk.platform.plugin.kernel.manifest.PluginManifestLoader;
import com.somirk.platform.plugin.kernel.manifest.PluginNavigationLoader;
import com.somirk.platform.plugin.kernel.migration.PluginMigrationRunner;
import com.somirk.platform.plugin.kernel.model.PluginLifecyclePhase;
import com.somirk.platform.plugin.kernel.model.PluginMetadata;
import com.somirk.platform.plugin.kernel.model.PluginNavigationDefinition;
import com.somirk.platform.plugin.kernel.model.PluginStatus;
import com.somirk.platform.plugin.kernel.permission.PluginPermissionRegistrar;
import com.somirk.platform.plugin.kernel.persistence.PluginPersistenceMapper;
import com.somirk.platform.plugin.kernel.pf4j.Pf4jPluginHost;
import com.somirk.platform.plugin.kernel.registry.PluginRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service
public class PluginLifecycleManager {
    private final Path pluginsRoot;
    private final PluginManifestLoader manifestLoader;
    private final PluginNavigationLoader navigationLoader;
    private final PluginMigrationRunner migrationRunner;
    private final PluginPermissionRegistrar permissionRegistrar;
    private final PluginPersistenceMapper persistenceMapper;
    private final PluginRegistry pluginRegistry;
    private final Pf4jPluginHost pf4jPluginHost;
    private final ObjectMapper objectMapper;

    public PluginLifecycleManager(
            @Value("${somirk.plugins.root:./plugins-runtime}") String pluginsRoot,
            PluginManifestLoader manifestLoader,
            PluginNavigationLoader navigationLoader,
            PluginMigrationRunner migrationRunner,
            PluginPermissionRegistrar permissionRegistrar,
            PluginPersistenceMapper persistenceMapper,
            PluginRegistry pluginRegistry,
            Pf4jPluginHost pf4jPluginHost,
            ObjectMapper objectMapper) {
        this.pluginsRoot = Path.of(pluginsRoot).toAbsolutePath().normalize();
        this.manifestLoader = manifestLoader;
        this.navigationLoader = navigationLoader;
        this.migrationRunner = migrationRunner;
        this.permissionRegistrar = permissionRegistrar;
        this.persistenceMapper = persistenceMapper;
        this.pluginRegistry = pluginRegistry;
        this.pf4jPluginHost = pf4jPluginHost;
        this.objectMapper = objectMapper;
    }

    public synchronized String install(MultipartFile file) throws IOException {
        phase(PluginLifecyclePhase.INSTALL);
        var packagePath = storePackage(file);
        var manifest = manifestLoader.load(packagePath);
        phase(PluginLifecyclePhase.VALIDATE);
        validate(manifest, packagePath);
        var checksum = checksum(packagePath);
        var navigation = navigationLoader.load(packagePath, manifest.navigation);
        var permissions = manifest.permissionDeclarations();

        phase(PluginLifecyclePhase.MIGRATE);
        migrationRunner.migrate(manifest.id, manifest.version, packagePath, manifest.migration);

        phase(PluginLifecyclePhase.REGISTER);
        permissionRegistrar.register(manifest.id, permissions);
        var metadata = buildMetadata(manifest, packagePath, checksum, navigation, PluginStatus.REGISTERED);
        pluginRegistry.register(metadata, navigation);
        persist(metadata, manifest);

        phase(PluginLifecyclePhase.START);
        pf4jPluginHost.load(packagePath);
        pf4jPluginHost.start(manifest.id);
        pluginRegistry.updateStatus(manifest.id, PluginStatus.RUNNING);
        persistenceMapper.updateStatus(manifest.id, PluginStatus.RUNNING.name());
        phase(PluginLifecyclePhase.RUNNING);
        return manifest.id;
    }

    public synchronized void start(String pluginId) {
        var metadata = requireMetadata(pluginId);
        pf4jPluginHost.load(metadata.packagePath());
        pf4jPluginHost.start(pluginId);
        pluginRegistry.updateStatus(pluginId, PluginStatus.RUNNING);
        persistenceMapper.updateStatus(pluginId, PluginStatus.RUNNING.name());
    }

    public synchronized void stop(String pluginId) {
        phase(PluginLifecyclePhase.STOP);
        pf4jPluginHost.stop(pluginId);
        pluginRegistry.updateStatus(pluginId, PluginStatus.STOPPED);
        persistenceMapper.updateStatus(pluginId, PluginStatus.STOPPED.name());
    }

    public synchronized void uninstall(String pluginId) throws IOException {
        phase(PluginLifecyclePhase.UNINSTALL);
        var metadata = pluginRegistry.find(pluginId).orElse(null);
        if (metadata != null) {
            if (metadata.status() == PluginStatus.RUNNING) {
                stop(pluginId);
            }
            if (pf4jPluginHost.runtimeState(pluginId) != null) {
                pf4jPluginHost.unload(pluginId);
            }
            Files.deleteIfExists(metadata.packagePath());
            pluginRegistry.unregister(pluginId);
        }
        persistenceMapper.updateStatus(pluginId, PluginStatus.UNINSTALLED.name());
    }

    public synchronized void recoverOnStartup() throws Exception {
        pf4jPluginHost.initialize();
        for (var record : persistenceMapper.findRecoverable()) {
            var packagePath = Path.of(persistenceMapper.findLatestPackagePath(record.id()));
            if (!Files.exists(packagePath)) {
                continue;
            }
            var manifest = manifestLoader.load(packagePath);
            var navigation = navigationLoader.load(packagePath, manifest.navigation);
            var metadata = buildMetadata(
                    manifest,
                    packagePath,
                    record.packageChecksum(),
                    navigation,
                    PluginStatus.valueOf(record.status()));
            pluginRegistry.register(metadata, navigation);
            pf4jPluginHost.load(packagePath);
            if (metadata.status() == PluginStatus.RUNNING) {
                pf4jPluginHost.start(record.id());
                pluginRegistry.updateStatus(record.id(), PluginStatus.RUNNING);
            }
        }
    }

    public List<Map<String, Object>> list() {
        return pluginRegistry.listAll().stream().map(metadata -> Map.<String, Object>of(
                "id", metadata.id(),
                "name", metadata.name(),
                "version", metadata.version(),
                "status", metadata.status().name(),
                "installedAt", metadata.installedAt() == null ? "" : metadata.installedAt().toString(),
                "frontend", metadata.frontendEntry() == null ? "" : metadata.frontendEntry()
        )).toList();
    }

    public List<PlatformContribution> contributions(String pluginId) {
        var metadata = requireMetadata(pluginId);
        if (metadata.status() != PluginStatus.RUNNING) {
            throw new IllegalStateException("插件未运行，不能访问其贡献内容");
        }
        return pf4jPluginHost.extensions(PlatformContribution.class, pluginId);
    }

    private PluginMetadata requireMetadata(String pluginId) {
        return pluginRegistry.find(pluginId)
                .orElseThrow(() -> new IllegalArgumentException("插件不存在：" + pluginId));
    }

    private Path storePackage(MultipartFile file) throws IOException {
        Files.createDirectories(pluginsRoot);
        var originalName = file.getOriginalFilename();
        if (originalName == null || !(originalName.endsWith(".jar") || originalName.endsWith(".zip"))) {
            throw new IllegalArgumentException("插件包必须是 JAR 或 ZIP 文件");
        }
        var target = pluginsRoot.resolve(Path.of(originalName).getFileName()).normalize();
        if (!target.startsWith(pluginsRoot)) {
            throw new IllegalArgumentException("插件文件名非法");
        }
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    private void validate(PluginManifestLoader.PluginManifestDocument manifest, Path packagePath) {
        if (manifest.id == null || manifest.id.isBlank()) {
            throw new IllegalArgumentException("plugin.json 缺少 id");
        }
        if (manifest.version == null || manifest.version.isBlank()) {
            throw new IllegalArgumentException("plugin.json 缺少 version");
        }
        if (manifest.name == null || manifest.name.isBlank()) {
            throw new IllegalArgumentException("plugin.json 缺少 name");
        }
        if (!Files.exists(packagePath)) {
            throw new IllegalArgumentException("插件包不存在");
        }
    }

    private PluginMetadata buildMetadata(
            PluginManifestLoader.PluginManifestDocument manifest,
            Path packagePath,
            String checksum,
            List<PluginNavigationDefinition> navigation,
            PluginStatus status) {
        return new PluginMetadata(
                manifest.id,
                manifest.name,
                manifest.version,
                manifest.platformApi,
                status,
                packagePath,
                checksum,
                manifest.frontend,
                manifest.permissionDeclarations(),
                navigation,
                manifest.migration,
                Instant.now(),
                Instant.now());
    }

    private void persist(PluginMetadata metadata, PluginManifestLoader.PluginManifestDocument manifest) throws IOException {
        persistenceMapper.upsertPlugin(
                metadata.id(),
                metadata.version(),
                metadata.status().name(),
                metadata.packageChecksum());
        persistenceMapper.upsertVersion(
                metadata.id(),
                metadata.version(),
                objectMapper.writeValueAsString(manifest),
                metadata.packagePath().toString());
    }

    private String checksum(Path packagePath) throws IOException {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(packagePath)) {
                var buffer = new byte[8192];
                int read;
                while ((read = input.read(buffer)) > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception exception) {
            throw new IllegalStateException("无法计算插件包摘要", exception);
        }
    }

    private void phase(PluginLifecyclePhase phase) {
        // 生命周期阶段锚点，便于后续接入审计与事件总线。
    }
}
