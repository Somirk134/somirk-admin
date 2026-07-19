package com.somirk.platform.plugin.kernel.model;

public record PluginNavigationDefinition(
        String id,
        String parentId,
        String name,
        String path,
        String icon,
        String permission,
        String type,
        int sort) {
}
