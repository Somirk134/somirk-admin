package com.somirk.platform.plugin.kernel.model;

import java.time.Instant;
import java.nio.file.Path;
import java.util.List;

public record PluginMetadata(
        String id,
        String name,
        String version,
        String platformApi,
        PluginStatus status,
        Path packagePath,
        String packageChecksum,
        String frontendEntry,
        List<PluginPermissionDeclaration> permissions,
        List<PluginNavigationDefinition> navigation,
        String migrationPath,
        Instant installedAt,
        Instant updatedAt) {
}
