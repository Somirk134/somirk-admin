package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.filter.NavigationPermissionFilter;
import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.navigation.support.NavigationTreeBuilder;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class NavigationService {
    private final NavigationAggregator aggregator;
    private final NavigationPermissionFilter permissionFilter;

    public NavigationService(NavigationAggregator aggregator, NavigationPermissionFilter permissionFilter) {
        this.aggregator = aggregator;
        this.permissionFilter = permissionFilter;
    }

    public List<NavigationItem> getNavigationTree(Collection<String> permissions) {
        var aggregated = aggregator.aggregate();
        var filtered = permissionFilter.filter(aggregated, permissions);
        return permissionFilter.pruneEmptyDirectories(NavigationTreeBuilder.buildTree(filtered));
    }

    public List<NavigationItem> getNavigationRoutes(Collection<String> permissions) {
        return NavigationTreeBuilder.flattenRoutes(getNavigationTree(permissions));
    }
}
