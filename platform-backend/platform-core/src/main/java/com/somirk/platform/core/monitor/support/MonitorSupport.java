package com.somirk.platform.core.monitor.support;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class MonitorSupport {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter MONITOR_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private MonitorSupport() {
    }

    public static String formatMonitorDateTime(Instant value) {
        if (value == null) {
            return "";
        }
        return MONITOR_DATE_TIME.withZone(ZONE).format(value);
    }

    public static int toMonitorStatus(String status) {
        return "SUCCESS".equalsIgnoreCase(status) ? 0 : 1;
    }

    public static String toDbStatus(Integer status) {
        if (status == null) {
            return null;
        }
        return status == 0 ? "SUCCESS" : "FAIL";
    }

    public static int inferBusinessType(String requestMethod) {
        if (requestMethod == null) {
            return 0;
        }
        return switch (requestMethod.toUpperCase()) {
            case "POST" -> 1;
            case "PUT", "PATCH" -> 2;
            case "DELETE" -> 3;
            case "GET" -> 4;
            default -> 0;
        };
    }

    public static String resolveLoginLocation(String ip) {
        if (ip == null || ip.isBlank()) {
            return "未知";
        }
        if ("127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "本地";
        }
        if (ip.startsWith("10.") || ip.startsWith("192.168.") || ip.matches("172\\.(1[6-9]|2\\d|3[01])\\..*")) {
            return "内网";
        }
        return "未知";
    }

    public static String parseBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown";
        }
        var ua = userAgent;
        if (ua.contains("Edg/")) {
            return "Edge " + extractVersion(ua, "Edg/");
        }
        if (ua.contains("Chrome/")) {
            return "Chrome " + extractVersion(ua, "Chrome/");
        }
        if (ua.contains("Firefox/")) {
            return "Firefox " + extractVersion(ua, "Firefox/");
        }
        if (ua.contains("Safari/") && ua.contains("Version/")) {
            return "Safari " + extractVersion(ua, "Version/");
        }
        return "Unknown";
    }

    public static String parseOs(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown";
        }
        var ua = userAgent;
        if (ua.contains("Windows NT 10.0")) {
            return "Windows 10";
        }
        if (ua.contains("Windows NT 11.0") || ua.contains("Windows 11")) {
            return "Windows 11";
        }
        if (ua.contains("Mac OS X")) {
            return "macOS";
        }
        if (ua.contains("Android")) {
            return "Android";
        }
        if (ua.contains("Linux")) {
            return "Linux";
        }
        return "Unknown";
    }

    private static String extractVersion(String userAgent, String marker) {
        var start = userAgent.indexOf(marker);
        if (start < 0) {
            return "";
        }
        start += marker.length();
        var end = start;
        while (end < userAgent.length()) {
            var ch = userAgent.charAt(end);
            if (!(Character.isDigit(ch) || ch == '.')) {
                break;
            }
            end++;
        }
        var version = userAgent.substring(start, end);
        if (version.isEmpty()) {
            return "";
        }
        var parts = version.split("\\.");
        return parts.length > 0 ? parts[0] : version;
    }
}
