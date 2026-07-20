package com.somirk.platform.core.identity.config;

import com.mybatisflex.core.mybatis.FlexConfiguration;
import com.mybatisflex.spring.boot.ConfigurationCustomizer;
import com.somirk.platform.core.identity.support.UuidTypeHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration
public class MyBatisFlexTypeHandlerConfiguration {

    @Bean
    ConfigurationCustomizer uuidConfigurationCustomizer() {
        return (FlexConfiguration configuration) ->
                configuration.getTypeHandlerRegistry().register(UUID.class, UuidTypeHandler.class);
    }
}
