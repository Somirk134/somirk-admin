package com.somirk.platform.core.authorization;

import com.somirk.platform.core.authorization.model.PermissionPayloadView;
import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.session.SessionSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/permissions")
public class PermissionController {
    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping("/codes")
    @PreAuthorize("isAuthenticated()")
    PermissionPayloadView codes(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var permissions = permissionService.resolveCodes(userId).stream().sorted().toList();
        var grants = permissionService.resolveGrants(userId);
        return new PermissionPayloadView(permissions, grants);
    }
}
