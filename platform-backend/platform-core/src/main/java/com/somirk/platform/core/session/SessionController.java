package com.somirk.platform.core.session;

import com.somirk.platform.core.authorization.service.PermissionService;
import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.core.session.model.CsrfTokenView;
import com.somirk.platform.core.session.model.SessionUserView;
import com.somirk.platform.core.session.model.SessionView;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    ApiResponse<SessionView> current(Authentication authentication, HttpServletRequest request) {
        var userId = SessionSupport.requireUserId(request, authentication);
        var profile = identityService.requireUserProfile(userId);
        var permissions = permissionService.resolveCodes(userId).stream().sorted().toList();
        var grants = permissionService.resolveGrants(userId);
        return ApiResponse.ok(new SessionView(
                true,
                new SessionUserView(
                        profile.id().toString(),
                        profile.username(),
                        profile.displayName() == null ? "" : profile.displayName(),
                        profile.email() == null ? "" : profile.email(),
                        profile.phone() == null ? "" : profile.phone(),
                        profile.avatar() == null ? "" : profile.avatar()),
                permissions,
                grants), TraceId.current());
    }

    @GetMapping("/csrf")
    ApiResponse<CsrfTokenView> csrf(CsrfToken token) {
        return ApiResponse.ok(new CsrfTokenView(token.getHeaderName(), token.getToken()), TraceId.current());
    }
}
