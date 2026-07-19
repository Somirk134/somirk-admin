package com.somirk.platform.plugin.api;

import org.pf4j.ExtensionPoint;

import java.util.List;
import java.util.Map;

/** 插件只通过稳定贡献点接入平台，禁止直接替换核心 Spring Bean。 */
public interface PlatformContribution extends ExtensionPoint {
    default List<MenuContribution> menus() { return List.of(); }
    default List<WidgetContribution> widgets() { return List.of(); }
    default Map<String, Object> data() { return Map.of(); }
}

