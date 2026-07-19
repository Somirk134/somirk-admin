package com.somirk.platform.core.system.support;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpSupport {
    private ClientIpSupport() {
    }

    public static String resolve(HttpServletRequest request) {
        var forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
