package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NavigationAggregatorTest {
    @Mock
    private NavigationContributor platformContributor;

    @Mock
    private NavigationContributor pluginContributor;

    @Test
    void mergesContributorsInSourceOrder() {
        var tenantId = UUID.fromString("0190f6c4-6200-7000-8000-000000000001");
        when(platformContributor.source()).thenReturn("PLATFORM");
        when(pluginContributor.source()).thenReturn("PLUGIN");
        when(platformContributor.contribute(tenantId)).thenReturn(List.of(
                NavigationItem.builder().id("workbench").name("工作台").sort(10).source("PLATFORM").build()));
        when(pluginContributor.contribute(tenantId)).thenReturn(List.of(
                NavigationItem.builder().id("plugin:demo").name("示例").sort(1000).source("PLUGIN").build()));

        var aggregator = new NavigationAggregator(List.of(pluginContributor, platformContributor));
        var items = aggregator.aggregate(tenantId);

        assertThat(items).extracting(NavigationItem::id).containsExactly("workbench", "plugin:demo");
    }
}
