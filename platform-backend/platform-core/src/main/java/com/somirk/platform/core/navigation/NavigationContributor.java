package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;

import java.util.List;

/** 导航贡献点：从数据库等来源向聚合器注册菜单。 */
public interface NavigationContributor {
    String source();

    List<NavigationItem> contribute();
}
