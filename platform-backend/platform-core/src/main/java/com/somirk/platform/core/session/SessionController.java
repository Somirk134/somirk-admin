package com.somirk.platform.core.session;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/session")
public class SessionController {
    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000001");

    private final IdentityService identityService;
    private final PermissionService permissionService;

    public SessionController(IdentityService identityService, PermissionService permissionService) {
        this.identityService = identityService;
        this.permissionService = permissionService;
    }

    @GetMapping
    ApiResponse<Map<String, Object>> current(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var profile = identityService.requireUserProfile(userId);
        var tenantId = SessionSupport.resolveTenantId(request, userId, identityService);
        var permissions = permissionService.resolveCodes(userId, tenantId).stream().sorted().toList();
        var grants = permissionService.resolveGrants(userId, tenantId);
        var tenants = identityService.listUserTenants(userId).stream()
                .map(tenant -> Map.<String, Object>of("id", tenant.id(), "name", tenant.name(), "code", tenant.code()))
                .toList();
        return ApiResponse.ok(Map.of(
                "authenticated", true,
                "user", Map.of(
                        "id", profile.id(),
                        "username", profile.username(),
                        "displayName", profile.displayName(),
                        "email", profile.email() == null ? "" : profile.email()),
                "tenantId", tenantId,
                "permissions", permissions,
                "grants", grants,
                "tenants", tenants
        ), TraceId.current());
    }

    @GetMapping("/csrf")
    ApiResponse<Map<String, String>> csrf(CsrfToken token) {
        return ApiResponse.ok(Map.of("headerName", token.getHeaderName(), "token", token.getToken()), TraceId.current());
    }
}
