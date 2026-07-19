package com.somirk.platform.core.session;

import com.somirk.platform.shared.context.TenantContext;
import com.somirk.platform.shared.session.SessionAttributes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/** 租户只从服务端会话解析，不读取客户端可伪造的租户请求头。 */
public class TenantContextFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var session = request.getSession(false);
        var rawTenantId = session == null ? null : session.getAttribute(SessionAttributes.TENANT_ID);
        var tenantId = rawTenantId instanceof UUID value ? value : SessionController.DEFAULT_TENANT_ID;
        try (var ignored = TenantContext.bind(tenantId)) {
            filterChain.doFilter(request, response);
        }
    }
}
