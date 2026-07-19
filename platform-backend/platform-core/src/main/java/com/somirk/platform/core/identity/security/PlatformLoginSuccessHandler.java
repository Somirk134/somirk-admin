package com.somirk.platform.core.identity.security;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class PlatformLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final LogRecordService logRecordService;

    public PlatformLoginSuccessHandler(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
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
        logRecordService.recordLogin(principal.getUsername(), ClientIpSupport.resolve(request), true, "登录成功");
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
