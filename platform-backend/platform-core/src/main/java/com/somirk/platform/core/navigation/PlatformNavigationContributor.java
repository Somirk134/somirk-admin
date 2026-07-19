package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.entity.SysNavigation;
import com.somirk.platform.core.navigation.mapper.SysNavigationMapper;
import com.somirk.platform.core.navigation.model.NavigationItem;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class PlatformNavigationContributor implements NavigationContributor {
    public static final String SOURCE = "PLATFORM";

    private final SysNavigationMapper navigationMapper;

    public PlatformNavigationContributor(SysNavigationMapper navigationMapper) {
        this.navigationMapper = navigationMapper;
    }

    @Override
    public String source() {
        return SOURCE;
    }

    @Override
    public List<NavigationItem> contribute(UUID tenantId) {
        return navigationMapper.selectVisibleByTenant(tenantId).stream()
                .map(this::toItem)
                .toList();
    }

    private NavigationItem toItem(SysNavigation row) {
        return NavigationItem.builder()
                .id(row.getId())
                .parentId(row.getParentId())
                .name(row.getName())
                .path(row.getPath())
                .icon(row.getIcon())
                .permission(row.getPermission())
                .type(row.getType())
                .sort(row.getSort())
                .visible(row.isVisible())
                .source(SOURCE)
                .build();
    }
}
