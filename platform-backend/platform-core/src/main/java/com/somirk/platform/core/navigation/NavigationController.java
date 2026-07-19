package com.somirk.platform.core.navigation;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.session.SessionSupport;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/navigation")
public class NavigationController {
    private final NavigationService navigationService;
    private final IdentityService identityService;
    private final PermissionService permissionService;

    public NavigationController(
            NavigationService navigationService,
            IdentityService identityService,
            PermissionService permissionService) {
        this.navigationService = navigationService;
        this.identityService = identityService;
        this.permissionService = permissionService;
    }

    @GetMapping
    ApiResponse<List<NavigationItem>> navigation(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var tenantId = SessionSupport.resolveTenantId(request, userId, identityService);
        var permissions = permissionService.resolveCodes(userId, tenantId);
        return ApiResponse.ok(navigationService.getNavigationTree(tenantId, permissions), TraceId.current());
    }
}
