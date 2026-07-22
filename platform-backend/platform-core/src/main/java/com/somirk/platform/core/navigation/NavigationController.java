package com.somirk.platform.core.navigation;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.navigation.model.NavigationItem;
import com.somirk.platform.core.session.SessionSupport;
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
    private final PermissionService permissionService;

    public NavigationController(NavigationService navigationService, PermissionService permissionService) {
        this.navigationService = navigationService;
        this.permissionService = permissionService;
    }

    @GetMapping
    List<NavigationItem> navigation(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var permissions = permissionService.resolveCodes(userId);
        return navigationService.getNavigationTree(permissions);
    }
}
