package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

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
        when(platformContributor.source()).thenReturn("PLATFORM");
        when(pluginContributor.source()).thenReturn("PLUGIN");
        when(platformContributor.contribute()).thenReturn(List.of(
                NavigationItem.builder().id("workbench").name("工作台").sort(10).source("PLATFORM").build()));
        when(pluginContributor.contribute()).thenReturn(List.of(
                NavigationItem.builder().id("plugin:demo").name("示例").sort(1000).source("PLUGIN").build()));

        var aggregator = new NavigationAggregator(List.of(pluginContributor, platformContributor));
        var items = aggregator.aggregate();

        assertThat(items).extracting(NavigationItem::id).containsExactly("workbench", "plugin:demo");
    }
}
