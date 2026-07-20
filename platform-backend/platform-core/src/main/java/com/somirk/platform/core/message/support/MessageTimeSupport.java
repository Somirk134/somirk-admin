package com.somirk.platform.core.message.support;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class MessageTimeSupport {
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.of("Asia/Shanghai"));

    private MessageTimeSupport() {
    }

    public static String format(Instant instant) {
        if (instant == null) {
            return null;
        }
        return DATETIME.format(instant);
    }

    public static Instant now() {
        return Instant.now();
    }
}
