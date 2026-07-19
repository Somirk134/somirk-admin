package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.filter.NavigationPermissionFilter;
import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.navigation.support.NavigationTreeBuilder;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Service
public class NavigationService {
    private final NavigationAggregator aggregator;
    private final NavigationPermissionFilter permissionFilter;

    public NavigationService(NavigationAggregator aggregator, NavigationPermissionFilter permissionFilter) {
        this.aggregator = aggregator;
        this.permissionFilter = permissionFilter;
    }

    public List<NavigationItem> getNavigationTree(UUID tenantId, Collection<String> permissions) {
        var aggregated = aggregator.aggregate(tenantId);
        var filtered = permissionFilter.filter(aggregated, permissions);
        return NavigationTreeBuilder.buildTree(filtered);
    }

    public List<NavigationItem> getNavigationRoutes(UUID tenantId, Collection<String> permissions) {
        return NavigationTreeBuilder.flattenRoutes(getNavigationTree(tenantId, permissions));
    }
}
