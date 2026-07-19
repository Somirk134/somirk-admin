package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.plugin.kernel.model.PluginNavigationDefinition;
import com.somirk.platform.plugin.kernel.registry.PluginRegistry;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class PluginNavigationContributor implements NavigationContributor {
    public static final String SOURCE = "PLUGIN";

    private final PluginRegistry pluginRegistry;

    public PluginNavigationContributor(PluginRegistry pluginRegistry) {
        this.pluginRegistry = pluginRegistry;
    }

    @Override
    public String source() {
        return SOURCE;
    }

    @Override
    public List<NavigationItem> contribute(UUID tenantId) {
        return pluginRegistry.runningNavigation().stream()
                .map(this::toItem)
                .toList();
    }

    private NavigationItem toItem(PluginNavigationDefinition menu) {
        return NavigationItem.builder()
                .id("plugin:" + menu.id())
                .parentId(menu.parentId())
                .name(menu.name())
                .path(menu.path())
                .icon(menu.icon())
                .permission(menu.permission())
                .type(menu.type() == null ? "ROUTE" : menu.type())
                .sort(menu.sort())
                .visible(true)
                .source(SOURCE)
                .build();
    }
}
