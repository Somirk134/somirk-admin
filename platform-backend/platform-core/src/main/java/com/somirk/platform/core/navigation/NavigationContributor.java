package com.somirk.platform.core.navigation;

import com.somirk.platform.core.navigation.model.NavigationItem;

import java.util.List;
import java.util.UUID;

/** 导航贡献点：平台、插件等来源通过实现此接口向聚合器注册菜单。 */
public interface NavigationContributor {
    String source();

    List<NavigationItem> contribute(UUID tenantId);
}
