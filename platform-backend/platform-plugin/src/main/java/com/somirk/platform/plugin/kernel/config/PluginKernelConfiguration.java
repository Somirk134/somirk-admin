package com.somirk.platform.plugin.kernel.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.somirk.platform.plugin.kernel.persistence")
public class PluginKernelConfiguration {
    @Bean
    ObjectMapper pluginObjectMapper() {
        return new ObjectMapper();
    }
}
