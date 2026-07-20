package com.somirk.platform.dashboard;

import com.somirk.platform.core.dashboard.OnlineSessionCounter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBean(StringRedisTemplate.class)
public class RedisOnlineSessionCounter implements OnlineSessionCounter {
    private final StringRedisTemplate redisTemplate;
    private final String sessionKeyPattern;

    public RedisOnlineSessionCounter(
            StringRedisTemplate redisTemplate,
            @Value("${spring.session.redis.namespace:somirk:session}") String namespace) {
        this.redisTemplate = redisTemplate;
        this.sessionKeyPattern = namespace + ":sessions:*";
    }

    @Override
    public int count() {
        var keys = redisTemplate.keys(sessionKeyPattern);
        return keys == null ? 0 : keys.size();
    }
}
