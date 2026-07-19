package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Component
public class NavigationAggregator {
    private final List<NavigationContributor> contributors;

    public NavigationAggregator(List<NavigationContributor> contributors) {
        this.contributors = contributors.stream()
                .sorted(Comparator.comparing(NavigationContributor::source))
                .toList();
    }

    public List<NavigationItem> aggregate(UUID tenantId) {
        var items = new ArrayList<NavigationItem>();
        for (var contributor : contributors) {
            items.addAll(contributor.contribute(tenantId));
        }
        return items.stream()
                .sorted(Comparator.comparingInt(NavigationItem::sort).thenComparing(NavigationItem::name))
                .toList();
    }
}
