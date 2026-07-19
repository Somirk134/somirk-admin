package com.somirk.platform.plugin.kernel.registry;

import com.somirk.platform.plugin.kernel.model.PluginMetadata;
import com.somirk.platform.plugin.kernel.model.PluginNavigationDefinition;
import com.somirk.platform.plugin.kernel.model.PluginStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PluginRegistry {
    private final Map<String, PluginMetadata> plugins = new ConcurrentHashMap<>();
    private final Map<String, List<PluginNavigationDefinition>> navigation = new ConcurrentHashMap<>();

    public synchronized void register(PluginMetadata metadata, List<PluginNavigationDefinition> navigationItems) {
        plugins.put(metadata.id(), metadata);
        navigation.put(metadata.id(), List.copyOf(navigationItems));
    }

    public synchronized void updateStatus(String pluginId, PluginStatus status) {
        var current = plugins.get(pluginId);
        if (current == null) {
            return;
        }
        plugins.put(pluginId, new PluginMetadata(
                current.id(),
                current.name(),
                current.version(),
                current.platformApi(),
                status,
                current.packagePath(),
                current.packageChecksum(),
                current.frontendEntry(),
                current.permissions(),
                current.navigation(),
                current.migrationPath(),
                current.installedAt(),
                java.time.Instant.now()));
    }

    public synchronized void unregister(String pluginId) {
        plugins.remove(pluginId);
        navigation.remove(pluginId);
    }

    public Optional<PluginMetadata> find(String pluginId) {
        return Optional.ofNullable(plugins.get(pluginId));
    }

    public List<PluginMetadata> listAll() {
        return plugins.values().stream()
                .sorted(Comparator.comparing(PluginMetadata::id))
                .toList();
    }

    public List<PluginNavigationDefinition> runningNavigation() {
        var items = new ArrayList<PluginNavigationDefinition>();
        plugins.values().stream()
                .filter(metadata -> metadata.status() == PluginStatus.RUNNING)
                .sorted(Comparator.comparing(PluginMetadata::id))
                .forEach(metadata -> items.addAll(navigation.getOrDefault(metadata.id(), List.of())));
        return items;
    }
}
