package com.somirk.platform.core.monitor.ssh;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;

import jakarta.servlet.http.HttpSession;
import java.util.Map;

@Configuration
@EnableWebSocket
public class SshWebSocketConfiguration implements WebSocketConfigurer {
    private final SshWebSocketHandler sshWebSocketHandler;

    public SshWebSocketConfiguration(SshWebSocketHandler sshWebSocketHandler) {
        this.sshWebSocketHandler = sshWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(sshWebSocketHandler, "/ws/ssh")
                .addInterceptors(new SessionAuthHandshakeInterceptor())
                .setAllowedOriginPatterns("*");
    }

    /**
     * 握手时校验已登录（Session Cookie）。开发环境经 Vite 代理时需带 credentials。
     */
    static final class SessionAuthHandshakeInterceptor implements HandshakeInterceptor {
        @Override
        public boolean beforeHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Map<String, Object> attributes) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()
                    && !"anonymousUser".equals(String.valueOf(authentication.getPrincipal()))) {
                attributes.put("username", authentication.getName());
                return true;
            }
            if (request instanceof ServletServerHttpRequest servletRequest) {
                HttpSession httpSession = servletRequest.getServletRequest().getSession(false);
                if (httpSession != null) {
                    Object context = httpSession.getAttribute(
                            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
                    if (context instanceof SecurityContext securityContext) {
                        Authentication auth = securityContext.getAuthentication();
                        if (auth != null && auth.isAuthenticated()
                                && !"anonymousUser".equals(String.valueOf(auth.getPrincipal()))) {
                            attributes.put("username", auth.getName());
                            return true;
                        }
                    }
                }
            }
            return false;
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
