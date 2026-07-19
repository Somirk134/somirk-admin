package com.somirk.platform.plugin.kernel.registry;

import com.somirk.platform.plugin.kernel.model.PluginMetadata;
import com.somirk.platform.plugin.kernel.model.PluginNavigationDefinition;
import com.somirk.platform.plugin.kernel.model.PluginPermissionDeclaration;
import com.somirk.platform.plugin.kernel.model.PluginStatus;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PluginRegistryTest {
    @Test
    void exposesNavigationOnlyForRunningPlugins() {
        var registry = new PluginRegistry();
        registry.register(metadata("a", PluginStatus.RUNNING), List.of(nav("a")));
        registry.register(metadata("b", PluginStatus.STOPPED), List.of(nav("b")));

        assertThat(registry.runningNavigation()).extracting(PluginNavigationDefinition::id)
                .containsExactly("a");
    }

    private PluginMetadata metadata(String id, PluginStatus status) {
        return new PluginMetadata(
                id, id, "1.0.0", ">=0.1.0", status, Path.of("plugin.jar"), "checksum", null,
                List.of(new PluginPermissionDeclaration("demo:read", "demo", "MENU")),
                List.of(), "db/migration", Instant.now(), Instant.now());
    }

    private PluginNavigationDefinition nav(String id) {
        return new PluginNavigationDefinition(id, null, id, "/" + id, "extension", "demo:read", "ROUTE", 10);
    }
}
