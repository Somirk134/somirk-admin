package com.somirk.platform.core.authorization.config;

import com.somirk.platform.core.authorization.event.PermissionChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration
@EnableMethodSecurity
public class AuthorizationConfiguration {
    private static final Logger log = LoggerFactory.getLogger(AuthorizationConfiguration.class);

    @EventListener
    void onPermissionChanged(PermissionChangedEvent event) {
        log.debug("Permission changed for user={}", event.userId());
    }
}
