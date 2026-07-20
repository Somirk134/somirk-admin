package com.somirk.platform.monitor;

import com.somirk.platform.core.monitor.model.OnlineUserView;
import com.somirk.platform.core.monitor.service.FallbackOnlineSessionManager;
import com.somirk.platform.core.monitor.service.OnlineSessionManager;
import com.somirk.platform.core.monitor.support.MonitorSupport;
import com.somirk.platform.shared.session.SessionAttributes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Configuration
public class OnlineSessionManagerConfiguration {
    @Bean
    @ConditionalOnBean({SessionRepository.class, StringRedisTemplate.class})
    OnlineSessionManager redisOnlineSessionManager(
            SessionRepository<? extends Session> sessionRepository,
            StringRedisTemplate redisTemplate,
            @Value("${spring.session.redis.namespace:somirk:session}") String namespace) {
        return new RedisOnlineSessionManager(sessionRepository, redisTemplate, namespace);
    }

    @Bean
    @ConditionalOnMissingBean(OnlineSessionManager.class)
    OnlineSessionManager fallbackOnlineSessionManager() {
        return new FallbackOnlineSessionManager();
    }
}

class RedisOnlineSessionManager implements OnlineSessionManager {
    private final SessionRepository<? extends Session> sessionRepository;
    private final StringRedisTemplate redisTemplate;
    private final String sessionsKeyPrefix;

    RedisOnlineSessionManager(
            SessionRepository<? extends Session> sessionRepository,
            StringRedisTemplate redisTemplate,
            String namespace) {
        this.sessionRepository = sessionRepository;
        this.redisTemplate = redisTemplate;
        this.sessionsKeyPrefix = namespace + ":sessions:";
    }

    @Override
    public List<OnlineUserView> listOnlineUsers() {
        var keys = redisTemplate.keys(sessionsKeyPrefix + "*");
        if (keys == null || keys.isEmpty()) {
            return List.of();
        }
        var users = new ArrayList<OnlineUserView>();
        for (var key : keys) {
            if (key.contains(":expires:")) {
                continue;
            }
            var sessionId = key.substring(sessionsKeyPrefix.length());
            if (sessionId.isBlank()) {
                continue;
            }
            var session = sessionRepository.findById(sessionId);
            if (session == null || session.isExpired()) {
                continue;
            }
            var loginName = asString(session.getAttribute(SessionAttributes.LOGIN_NAME));
            if (loginName.isBlank()) {
                continue;
            }
            users.add(toOnlineUser(session));
        }
        users.sort(Comparator.comparing(OnlineUserView::loginTime).reversed());
        return users;
    }

    @Override
    public void kick(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return;
        }
        sessionRepository.deleteById(tokenId);
    }

    private OnlineUserView toOnlineUser(Session session) {
        var tokenId = session.getId();
        var loginName = asString(session.getAttribute(SessionAttributes.LOGIN_NAME));
        return new OnlineUserView(
                tokenId,
                tokenId,
                loginName,
                defaultText(asString(session.getAttribute(SessionAttributes.DEPT_NAME)), "-"),
                defaultText(asString(session.getAttribute(SessionAttributes.LOGIN_IP)), ""),
                defaultText(asString(session.getAttribute(SessionAttributes.LOGIN_LOCATION)), "未知"),
                defaultText(asString(session.getAttribute(SessionAttributes.BROWSER)), "Unknown"),
                defaultText(asString(session.getAttribute(SessionAttributes.OS)), "Unknown"),
                1,
                defaultText(asString(session.getAttribute(SessionAttributes.LOGIN_TIME)),
                        MonitorSupport.formatMonitorDateTime(session.getCreationTime())),
                MonitorSupport.formatMonitorDateTime(session.getLastAccessedTime()));
    }

    private String asString(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
