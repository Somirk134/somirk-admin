package com.somirk.platform.core.navigation.support;

import com.somirk.platform.core.navigation.model.NavigationItem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class NavigationTreeBuilder {
    private static final String ROOT_KEY = "";

    private NavigationTreeBuilder() {
    }

    public static List<NavigationItem> buildTree(List<NavigationItem> flatItems) {
        var childrenByParent = new HashMap<String, List<NavigationItem>>();
        for (var item : flatItems) {
            var parentKey = item.parentId() == null || item.parentId().isBlank() ? ROOT_KEY : item.parentId();
            childrenByParent.computeIfAbsent(parentKey, ignored -> new ArrayList<>()).add(item);
        }
        return buildChildren(ROOT_KEY, childrenByParent);
    }

    private static List<NavigationItem> buildChildren(String parentKey, Map<String, List<NavigationItem>> childrenByParent) {
        return childrenByParent.getOrDefault(parentKey, List.of()).stream()
                .map(item -> item.withChildren(buildChildren(item.id(), childrenByParent)))
                .sorted(Comparator.comparingInt(NavigationItem::sort).thenComparing(NavigationItem::name))
                .toList();
    }

    /** 将树形结构展平为路由注册用的列表（仅 ROUTE 类型且有 path）。 */
    public static List<NavigationItem> flattenRoutes(List<NavigationItem> tree) {
        var routes = new ArrayList<NavigationItem>();
        flatten(tree, routes);
        return routes;
    }

    private static void flatten(List<NavigationItem> items, List<NavigationItem> routes) {
        for (var item : items) {
            if ("ROUTE".equalsIgnoreCase(item.type()) && item.path() != null && !item.path().isBlank()) {
                routes.add(item);
            }
            if (!item.children().isEmpty()) {
                flatten(item.children(), routes);
            }
        }
    }
}
