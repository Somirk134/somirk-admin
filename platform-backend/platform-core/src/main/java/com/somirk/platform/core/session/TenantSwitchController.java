package com.somirk.platform.core.session;

import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantSwitchController {
    private final IdentityService identityService;

    public TenantSwitchController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PostMapping("/{tenantId}/switch")
    ApiResponse<Map<String, Object>> switchTenant(
            @PathVariable UUID tenantId,
            HttpServletRequest request,
            org.springframework.security.core.Authentication authentication) {
        var userId = SessionSupport.requireUserId(request, authentication);
        if (!identityService.isTenantMember(userId, tenantId)) {
            throw new IllegalArgumentException("当前用户不属于目标租户");
        }
        var session = request.getSession(true);
        session.setAttribute(SessionAttributes.TENANT_ID, tenantId);
        return ApiResponse.ok(Map.of("tenantId", tenantId), TraceId.current());
    }
}
