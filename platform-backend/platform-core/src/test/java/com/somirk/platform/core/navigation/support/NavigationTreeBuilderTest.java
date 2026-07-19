package com.somirk.platform.core.navigation.support;

import com.somirk.platform.core.navigation.model.NavigationItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NavigationTreeBuilderTest {
    @Test
    void buildsParentChildTree() {
        var flat = List.of(
                node("root", null, 1),
                node("child", "root", 2));
        var tree = NavigationTreeBuilder.buildTree(flat);
        assertThat(tree).hasSize(1);
        assertThat(tree.getFirst().id()).isEqualTo("root");
        assertThat(tree.getFirst().children()).extracting(NavigationItem::id).containsExactly("child");
    }

    @Test
    void flattensRouteNodes() {
        var tree = List.of(
                node("root", null, 1).withChildren(List.of(node("child", "root", 2))));
        var routes = NavigationTreeBuilder.flattenRoutes(tree);
        assertThat(routes).extracting(NavigationItem::id).containsExactly("root", "child");
    }

    private NavigationItem node(String id, String parentId, int sort) {
        return NavigationItem.builder()
                .id(id)
                .parentId(parentId)
                .name(id)
                .path("/" + id)
                .type("ROUTE")
                .sort(sort)
                .visible(true)
                .source("PLATFORM")
                .build();
    }
}
