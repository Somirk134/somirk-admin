package com.somirk.platform.monitor;

import com.somirk.platform.core.monitor.service.FallbackOnlineSessionManager;
import com.somirk.platform.core.monitor.service.OnlineSessionManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OnlineSessionManagerConfiguration {
    @Bean
    @ConditionalOnMissingBean(OnlineSessionManager.class)
    OnlineSessionManager fallbackOnlineSessionManager() {
        return new FallbackOnlineSessionManager();
    }
}
