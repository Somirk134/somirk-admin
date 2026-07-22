package com.somirk.platform.core.message.websocket;

import com.somirk.platform.shared.api.ApiExceptions;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class MessageWebSocketRegistry {
    private final Map<UUID, Set<WebSocketSession>> userSessions = new ConcurrentHashMap<>();

    public void bind(UUID userId, WebSocketSession session) {
        userSessions.computeIfAbsent(userId, key -> new CopyOnWriteArraySet<>()).add(session);
        session.getAttributes().put("userId", userId.toString());
    }

    public void unbind(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        if (userId == null) {
            return;
        }
        try {
            UUID id = UUID.fromString(String.valueOf(userId));
            Set<WebSocketSession> sessions = userSessions.get(id);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    userSessions.remove(id);
                }
            }
        } catch (IllegalArgumentException ignored) {
            // no-op
        }
    }

    public boolean isOnline(UUID userId) {
        Set<WebSocketSession> sessions = userSessions.get(userId);
        return sessions != null && sessions.stream().anyMatch(WebSocketSession::isOpen);
    }

    public Set<UUID> onlineUserIds() {
        return Set.copyOf(userSessions.keySet());
    }

    public void sendToUser(UUID userId, String payload) {
        Set<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        TextMessage message = new TextMessage(payload);
        for (WebSocketSession session : sessions) {
            if (!session.isOpen()) {
                continue;
            }
            try {
                synchronized (session) {
                    session.sendMessage(message);
                }
            } catch (IOException ignored) {
                // no-op
            }
        }
    }

    public void broadcast(String payload) {
        TextMessage message = new TextMessage(payload);
        for (Set<WebSocketSession> sessions : userSessions.values()) {
            for (WebSocketSession session : sessions) {
                if (!session.isOpen()) {
                    continue;
                }
                try {
                    synchronized (session) {
                        session.sendMessage(message);
                    }
                } catch (IOException ignored) {
                    // no-op
                }
            }
        }
    }
}
