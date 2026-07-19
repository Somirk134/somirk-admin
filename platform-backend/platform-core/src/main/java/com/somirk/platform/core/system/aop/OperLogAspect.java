package com.somirk.platform.core.system.aop;

import com.somirk.platform.core.identity.model.PlatformUserDetails;
import com.somirk.platform.core.system.service.LogRecordService;
import com.somirk.platform.core.system.support.ClientIpSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Aspect
@Component
public class OperLogAspect {
    private final LogRecordService logRecordService;

    public OperLogAspect(LogRecordService logRecordService) {
        this.logRecordService = logRecordService;
    }

    @Around("execution(* com.somirk.platform.core.system.SystemAdminController.*(..))")
    public Object aroundSystemAdmin(ProceedingJoinPoint joinPoint) throws Throwable {
        var request = currentRequest();
        if (request == null || isReadOnly(request.getMethod())) {
            return joinPoint.proceed();
        }
        var started = System.currentTimeMillis();
        var uri = request.getRequestURI();
        var module = resolveModule(uri);
        var action = resolveAction(request.getMethod(), joinPoint.getSignature().getName());
        var subject = currentSubject();
        try {
            var result = joinPoint.proceed();
            logRecordService.recordOper(
                    subject.userId(),
                    subject.username(),
                    subject.tenantId(),
                    module,
                    action,
                    request.getMethod(),
                    uri,
                    ClientIpSupport.resolve(request),
                    true,
                    null,
                    System.currentTimeMillis() - started);
            return result;
        } catch (Throwable error) {
            logRecordService.recordOper(
                    subject.userId(),
                    subject.username(),
                    subject.tenantId(),
                    module,
                    action,
                    request.getMethod(),
                    uri,
                    ClientIpSupport.resolve(request),
                    false,
                    truncate(error.getMessage()),
                    System.currentTimeMillis() - started);
            throw error;
        }
    }

    private boolean isReadOnly(String method) {
        return "GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method) || "OPTIONS".equalsIgnoreCase(method);
    }

    private HttpServletRequest currentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }

    private Subject currentSubject() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof PlatformUserDetails principal) {
            return new Subject(principal.getUserId(), principal.getUsername(), null);
        }
        return new Subject(null, null, null);
    }

    private String resolveModule(String uri) {
        if (uri.contains("/users")) return "用户管理";
        if (uri.contains("/roles")) return "角色管理";
        if (uri.contains("/menus")) return "菜单管理";
        if (uri.contains("/depts")) return "部门管理";
        if (uri.contains("/dict")) return "字典管理";
        if (uri.contains("/configs")) return "参数配置";
        if (uri.contains("/oper-logs") || uri.contains("/login-logs")) return "日志管理";
        return "系统管理";
    }

    private String resolveAction(String method, String methodName) {
        return method + " " + methodName;
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }

    private record Subject(UUID userId, String username, UUID tenantId) {
    }
}
