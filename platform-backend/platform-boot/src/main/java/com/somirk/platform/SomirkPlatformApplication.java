package com.somirk.platform;

import com.somirk.platform.boot.SomirkPlatformProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(SomirkPlatformProperties.class)
public class SomirkPlatformApplication {
    public static void main(String[] args) {
        SpringApplication.run(SomirkPlatformApplication.class, args);
    }
}
