package com.somirk.platform.core.message.websocket;

import cn.dev33.satoken.stp.StpUtil;
import com.somirk.platform.core.identity.entity.SysUser;
import com.somirk.platform.core.identity.service.IdentityService;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;
import java.util.UUID;

@Configuration
@EnableWebSocket
public class MessageWebSocketConfiguration implements WebSocketConfigurer {
    private final MessageWebSocketHandler messageWebSocketHandler;
    private final IdentityService identityService;

    public MessageWebSocketConfiguration(
            MessageWebSocketHandler messageWebSocketHandler,
            IdentityService identityService) {
        this.messageWebSocketHandler = messageWebSocketHandler;
        this.identityService = identityService;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(messageWebSocketHandler, "/ws/message")
                .addInterceptors(new TokenHandshakeInterceptor(identityService))
                .setAllowedOriginPatterns("*");
    }

    static final class TokenHandshakeInterceptor implements HandshakeInterceptor {
        private final IdentityService identityService;

        TokenHandshakeInterceptor(IdentityService identityService) {
            this.identityService = identityService;
        }

        @Override
        public boolean beforeHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Map<String, Object> attributes) {
            if (!(request instanceof ServletServerHttpRequest servletRequest)) {
                return false;
            }
            var httpRequest = servletRequest.getServletRequest();
            String token = httpRequest.getParameter(StpUtil.getTokenName());
            if (token == null || token.isBlank()) {
                token = httpRequest.getHeader(StpUtil.getTokenName());
            }
            if (token == null || token.isBlank()) {
                return false;
            }
            try {
                Object loginId = StpUtil.getLoginIdByToken(token);
                if (loginId == null) {
                    return false;
                }
                UUID userId = UUID.fromString(String.valueOf(loginId));
                SysUser user = identityService.findActiveUserById(userId).orElse(null);
                if (user == null) {
                    return false;
                }
                attributes.put("userId", userId.toString());
                attributes.put("username", user.getUsername());
                return true;
            } catch (Exception ex) {
                return false;
            }
        }

        @Override
        public void afterHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Exception exception) {
        }
    }
}
