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

@RestController
@RequestMapping("/api/v1/session")
public class SessionController {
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
        var permissions = permissionService.resolveCodes(userId).stream().sorted().toList();
        var grants = permissionService.resolveGrants(userId);
        return ApiResponse.ok(Map.of(
                "authenticated", true,
                "user", Map.of(
                        "id", profile.id(),
                        "username", profile.username(),
                        "displayName", profile.displayName(),
                        "email", profile.email() == null ? "" : profile.email(),
                        "phone", profile.phone() == null ? "" : profile.phone(),
                        "avatar", profile.avatar() == null ? "" : profile.avatar()),
                "permissions", permissions,
                "grants", grants
        ), TraceId.current());
    }

    @GetMapping("/csrf")
    ApiResponse<Map<String, String>> csrf(CsrfToken token) {
        return ApiResponse.ok(Map.of("headerName", token.getHeaderName(), "token", token.getToken()), TraceId.current());
    }
}
