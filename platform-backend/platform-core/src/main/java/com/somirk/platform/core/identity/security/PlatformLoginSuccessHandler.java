package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.identity.service.IdentityService;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class PlatformLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final IdentityService identityService;

    public PlatformLoginSuccessHandler(IdentityService identityService) {
        this.identityService = identityService;
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(false);
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, jakarta.servlet.ServletException {
        var principal = (PlatformUserDetails) authentication.getPrincipal();
        var session = request.getSession(true);
        session.setAttribute(SessionAttributes.USER_ID, principal.getUserId());
        session.setAttribute(SessionAttributes.TENANT_ID, identityService.resolvePrimaryTenantId(principal.getUserId()));
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
