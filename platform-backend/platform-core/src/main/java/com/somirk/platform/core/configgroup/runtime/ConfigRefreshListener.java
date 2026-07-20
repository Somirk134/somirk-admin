package com.somirk.platform.core.configgroup.runtime;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;

public class ConfigRefreshListener implements MessageListener {
    private final ConfigCacheService configCacheService;

    public ConfigRefreshListener(ConfigCacheService configCacheService) {
        this.configCacheService = configCacheService;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        if (message.getBody() == null) {
            return;
        }
        String code = new String(message.getBody());
        if ("*".equals(code)) {
            configCacheService.evictAll();
        } else {
            configCacheService.evict(code);
        }
    }
}
