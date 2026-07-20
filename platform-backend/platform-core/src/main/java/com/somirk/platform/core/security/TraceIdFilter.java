package com.somirk.platform.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 请求链路：写入 traceId，并对 /api 输出访问日志（方法、路径、状态码、耗时）。
 */
public class TraceIdFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(TraceIdFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var traceId = UUID.randomUUID().toString().replace("-", "");
        MDC.put("traceId", traceId);
        response.setHeader("X-Trace-Id", traceId);
        var started = System.currentTimeMillis();
        Exception error = null;
        try {
            filterChain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException ex) {
            error = ex;
            throw ex;
        } finally {
            var uri = request.getRequestURI();
            if (uri != null && uri.startsWith("/api/")) {
                var status = response.getStatus();
                if (error != null && status < 400) {
                    status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
                }
                log.info("{} {} -> {} ({}ms)",
                        request.getMethod(),
                        uri,
                        status,
                        System.currentTimeMillis() - started);
            }
            MDC.remove("traceId");
        }
    }
}
