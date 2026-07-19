package com.somirk.platform.core.navigation.filter;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Component
public class NavigationPermissionFilter {
    public List<NavigationItem> filter(List<NavigationItem> items, Collection<String> permissions) {
        return items.stream()
                .filter(item -> isAllowed(item, permissions))
                .sorted(Comparator.comparingInt(NavigationItem::sort).thenComparing(NavigationItem::name))
                .toList();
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
