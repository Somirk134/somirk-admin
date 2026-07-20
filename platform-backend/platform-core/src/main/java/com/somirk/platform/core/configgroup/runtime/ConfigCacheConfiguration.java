package com.somirk.platform.core.configgroup.runtime;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
@ConditionalOnBean(StringRedisTemplate.class)
public class ConfigCacheConfiguration {

    @Bean
    RedisMessageListenerContainer configCacheListenerContainer(
            RedisConnectionFactory connectionFactory,
            ConfigCacheService configCacheService) {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(
                new ConfigRefreshListener(configCacheService),
                new ChannelTopic(ConfigCacheKeys.CHANNEL));
        return container;
    }
}
