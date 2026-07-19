package com.somirk.platform.core.navigation.filter;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NavigationPermissionFilterTest {
    private final NavigationPermissionFilter filter = new NavigationPermissionFilter();

    @Test
    void keepsItemsWithoutPermissionRequirement() {
        var items = List.of(item("open", null));
        var result = filter.filter(items, List.of());
        assertThat(result).hasSize(1);
    }

    @Test
    void filtersByGrantedPermissions() {
        var items = List.of(
                item("workbench", "workbench:read"),
                item("plugins", "platform:plugin:manage"),
                item("admin", "system:admin"));
        var result = filter.filter(items, List.of("workbench:read"));
        assertThat(result).extracting(NavigationItem::id).containsExactly("workbench");
    }

    @Test
    void hidesInvisibleItems() {
        var items = List.of(NavigationItem.builder().id("hidden").visible(false).permission("workbench:read").build());
        var result = filter.filter(items, List.of("workbench:read"));
        assertThat(result).isEmpty();
    }

    private NavigationItem item(String id, String permission) {
        return NavigationItem.builder().id(id).name(id).permission(permission).sort(1).visible(true).source("PLATFORM").build();
    }
}
