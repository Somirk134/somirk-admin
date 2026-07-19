package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NavigationAggregatorTest {
    @Test
    void mergesContributorsAndSorts() {
        var platformContributor = mock(NavigationContributor.class);
        when(platformContributor.source()).thenReturn("PLATFORM");
        when(platformContributor.contribute()).thenReturn(List.of(
                NavigationItem.builder().id("dashboard").name("控制台").sort(10).source("PLATFORM").build()));

        var aggregator = new NavigationAggregator(List.of(platformContributor));
        var items = aggregator.aggregate();

        assertThat(items).extracting(NavigationItem::id).containsExactly("dashboard");
    }
}
