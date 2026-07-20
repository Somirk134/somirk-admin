package com.somirk.platform.core.session.model;

import com.somirk.platform.core.authorization.model.PermissionGrant;

import java.util.List;

public record SessionView(
        boolean authenticated,
        SessionUserView user,
        List<String> permissions,
        List<PermissionGrant> grants) {
}
