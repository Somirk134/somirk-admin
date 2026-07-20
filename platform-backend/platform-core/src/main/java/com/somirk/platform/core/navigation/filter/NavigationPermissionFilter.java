package com.somirk.platform.core.navigation.filter;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * 先按权限过滤叶子，再保留仍有可见子节点的目录（与常见后台菜单行为一致）。
 */
@Component
public class NavigationPermissionFilter {
    public List<NavigationItem> filter(List<NavigationItem> items, Collection<String> permissions) {
        return items.stream()
                .filter(item -> isAllowed(item, permissions))
                .sorted(Comparator.comparingInt(NavigationItem::sort).thenComparing(NavigationItem::name))
                .toList();
    }

    /**
     * 对已建树的结果再剪枝：去掉没有子菜单的空目录。
     */
    public List<NavigationItem> pruneEmptyDirectories(List<NavigationItem> tree) {
        var result = new ArrayList<NavigationItem>();
        for (var item : tree) {
            var children = pruneEmptyDirectories(item.children());
            if ("DIR".equalsIgnoreCase(item.type()) && children.isEmpty()) {
                continue;
            }
            result.add(item.withChildren(children));
        }
        return result;
    }

    private boolean isAllowed(NavigationItem item, Collection<String> permissions) {
        if (!item.visible()) {
            return false;
        }
        if (item.permission() == null || item.permission().isBlank()) {
            return true;
        }
        return permissions.contains(item.permission());
    }
}
