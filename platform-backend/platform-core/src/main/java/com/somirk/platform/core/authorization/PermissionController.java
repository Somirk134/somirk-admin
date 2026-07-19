package com.somirk.platform.core.authorization;

import com.somirk.platform.core.authorization.model.PermissionGrant;
import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.session.SessionSupport;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/permissions")
public class PermissionController {
    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    ApiResponse<List<PermissionGrant>> current(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        return ApiResponse.ok(permissionService.resolveGrants(userId), TraceId.current());
    }

    @GetMapping("/codes")
    @PreAuthorize("isAuthenticated()")
    ApiResponse<Map<String, Object>> codes(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var grants = permissionService.resolveGrants(userId);
        return ApiResponse.ok(Map.of(
                "permissions", grants.stream().map(PermissionGrant::code).toList(),
                "grants", grants
        ), TraceId.current());
    }
}
