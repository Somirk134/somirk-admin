package com.somirk.platform.core.authorization.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import com.somirk.platform.core.authorization.event.PermissionChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
@EnableMethodSecurity
public class AuthorizationConfiguration {
    private static final Logger log = LoggerFactory.getLogger(AuthorizationConfiguration.class);

    /** 预留监听点：未来可在此刷新 Session 权限与 Navigation 缓存。 */
    @EventListener
    void onPermissionChanged(PermissionChangedEvent event) {
        log.debug("Permission changed for user={} tenant={}", event.userId(), event.tenantId());
    }
}
