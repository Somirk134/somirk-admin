package com.somirk.platform.core.navigation.model;

import java.util.List;

public record NavigationItem(
        String id,
        String parentId,
        String name,
        String path,
        String icon,
        String permission,
        String type,
        int sort,
        boolean visible,
        String source,
        List<NavigationItem> children) {

    public static Builder builder() {
        return new Builder();
    }

    public NavigationItem withChildren(List<NavigationItem> children) {
        return new NavigationItem(id, parentId, name, path, icon, permission, type, sort, visible, source, children);
    }

    public static final class Builder {
        private String id;
        private String parentId;
        private String name;
        private String path;
        private String icon;
        private String permission;
        private String type = "ROUTE";
        private int sort;
        private boolean visible = true;
        private String source;
        private List<NavigationItem> children = List.of();

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder parentId(String parentId) {
            this.parentId = parentId;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder icon(String icon) {
            this.icon = icon;
            return this;
        }

        public Builder permission(String permission) {
            this.permission = permission;
            return this;
        }

        public Builder type(String type) {
            this.type = type;
            return this;
        }

        public Builder sort(int sort) {
            this.sort = sort;
            return this;
        }

        public Builder visible(boolean visible) {
            this.visible = visible;
            return this;
        }

        public Builder source(String source) {
            this.source = source;
            return this;
        }

        public Builder children(List<NavigationItem> children) {
            this.children = children;
            return this;
        }

        public NavigationItem build() {
            return new NavigationItem(id, parentId, name, path, icon, permission, type, sort, visible, source, children);
        }
    }
}
