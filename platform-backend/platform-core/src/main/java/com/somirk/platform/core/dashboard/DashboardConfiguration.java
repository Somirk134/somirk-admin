package com.somirk.platform.core.dashboard;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(SomirkPlatformProperties.class)
public class DashboardConfiguration {
}
