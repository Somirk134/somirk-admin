package com.somirk.platform.core.monitor.support;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class MonitorAsyncConfiguration {
    @Bean(name = "apiAccessRecordExecutor")
    Executor apiAccessRecordExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("api-access-");
        executor.initialize();
        return executor;
    }

    @Bean(name = "operLogRecordExecutor")
    Executor operLogRecordExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(2000);
        executor.setThreadNamePrefix("oper-log-");
        executor.initialize();
        return executor;
    }
}
