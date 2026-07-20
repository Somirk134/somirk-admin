package com.somirk.platform.core.configgroup.runtime;

public final class ConfigCacheKeys {
    public static final String PREFIX = "somirk:config:";
    public static final String CHANNEL = "somirk:config:refresh";

    private ConfigCacheKeys() {
    }

    public static String key(String groupCode) {
        return PREFIX + groupCode;
    }
}
