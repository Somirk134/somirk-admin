package com.somirk.platform.monitor;

import com.somirk.platform.core.monitor.service.FallbackOnlineSessionManager;
import com.somirk.platform.core.monitor.service.OnlineSessionManager;
import com.somirk.platform.core.monitor.service.SaTokenOnlineSessionManager;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class OnlineSessionManagerConfiguration {
    @Bean
    @Primary
    OnlineSessionManager saTokenOnlineSessionManager(SaTokenOnlineSessionManager manager) {
        return manager;
    }

    @Bean
    @ConditionalOnMissingBean(OnlineSessionManager.class)
    OnlineSessionManager fallbackOnlineSessionManager() {
        return new FallbackOnlineSessionManager();
    }
}
