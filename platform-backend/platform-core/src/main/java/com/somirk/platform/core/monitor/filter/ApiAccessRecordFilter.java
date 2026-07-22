package com.somirk.platform.core.monitor.filter;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.monitor.support.ApiAccessRecordAsyncService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;

@Component
public class ApiAccessRecordFilter extends OncePerRequestFilter {
    private final ApiAccessRecordAsyncService apiAccessRecordAsyncService;

    public ApiAccessRecordFilter(ApiAccessRecordAsyncService apiAccessRecordAsyncService) {
        this.apiAccessRecordAsyncService = apiAccessRecordAsyncService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        var path = request.getRequestURI();
        if (path == null) {
            return true;
        }
        if (!path.startsWith("/api/v1/")) {
            return true;
        }
        if (path.startsWith("/api/v1/monitor/api-access")) {
            return true;
        }
        if (path.startsWith("/actuator")) {
            return true;
        }
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var started = Instant.now();
        var beginMs = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            try {
                var ended = Instant.now();
                var statusCode = response.getStatus();
                var success = statusCode >= 200 && statusCode < 400 ? 1 : 0;
                apiAccessRecordAsyncService.recordAsync(
                        request.getRequestURI(),
                        request.getMethod(),
                        statusCode,
                        success,
                        (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - beginMs),
                        ClientIpSupport.resolve(request),
                        resolveUserId(),
                        started,
                        ended);
            } catch (Exception ignored) {
                // 访问统计失败不影响主请求
            }
        }
    }

    private String resolveUserId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            return principal.getUserId().toString();
        }
        return null;
    }
}
