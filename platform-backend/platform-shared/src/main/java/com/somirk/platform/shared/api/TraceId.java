package com.somirk.platform.shared.api;

import org.slf4j.MDC;

public final class TraceId {
    private TraceId() {
    }

    public static String current() {
        return MDC.get("traceId") == null ? "local" : MDC.get("traceId");
    }
}

