package com.somirk.platform.core.message.websocket;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.message.model.ChatGroupMessageSendRequest;
import com.somirk.platform.core.message.model.ChatSendRequest;
import com.somirk.platform.core.message.service.ChatService;
import com.somirk.platform.core.message.service.NoticeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.UUID;

@Component
public class MessageWebSocketHandler extends TextWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(MessageWebSocketHandler.class);

    private final ObjectMapper objectMapper;
    private final MessageWebSocketRegistry registry;
    private final ChatService chatService;
    private final NoticeService noticeService;
    private final MessagePushService pushService;

    public MessageWebSocketHandler(
            ObjectMapper objectMapper,
            MessageWebSocketRegistry registry,
            ChatService chatService,
            NoticeService noticeService,
            MessagePushService pushService) {
        this.objectMapper = objectMapper;
        this.registry = registry;
        this.chatService = chatService;
        this.noticeService = noticeService;
        this.pushService = pushService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        if (userId == null) {
            closeQuietly(session);
            return;
        }
        try {
            UUID id = UUID.fromString(String.valueOf(userId));
            registry.bind(id, session);
            sendJson(session, envelope("connected", objectMapper.createObjectNode().put("userId", id.toString())));
            pushUnread(id);
        } catch (Exception ex) {
            closeQuietly(session);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        UUID userId = currentUserId(session);
        if (userId == null) {
            closeQuietly(session);
            return;
        }
        JsonNode json = objectMapper.readTree(message.getPayload());
        String type = json.path("type").asString("");
        switch (type) {
            case "ping" -> sendJson(session, envelope("pong", objectMapper.createObjectNode()));
            case "chat" -> handleChat(session, userId, json);
            case "groupChat" -> handleGroupChat(session, userId, json);
            default -> sendJson(session, envelope("error", objectMapper.createObjectNode().put("message", "未知消息类型")));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        registry.unbind(session);
    }

    private void handleChat(WebSocketSession session, UUID userId, JsonNode json) throws Exception {
        String receiverId = json.path("receiverId").asString("");
        String content = json.path("content").asString("");
        int msgType = json.path("msgType").asInt(1);
        var view = chatService.send(userId, new ChatSendRequest(receiverId, content, msgType));
        ObjectNode data = objectMapper.valueToTree(view);
        ObjectNode frame = envelope("chat", data);
        sendJson(session, frame);
        registry.sendToUser(UUID.fromString(receiverId), objectMapper.writeValueAsString(frame));
    }

    private void handleGroupChat(WebSocketSession session, UUID userId, JsonNode json) throws Exception {
        String groupId = json.path("groupId").asString("");
        String content = json.path("content").asString("");
        int msgType = json.path("msgType").asInt(1);
        var view = chatService.sendGroupMessage(userId, UUID.fromString(groupId), new ChatGroupMessageSendRequest(content, msgType));
        ObjectNode data = objectMapper.valueToTree(view);
        ObjectNode frame = envelope("groupChat", data);
        sendJson(session, frame);
        String payload = objectMapper.writeValueAsString(frame);
        for (UUID memberId : chatService.groupMemberIds(UUID.fromString(groupId))) {
            if (!memberId.equals(userId)) {
                registry.sendToUser(memberId, payload);
            }
        }
    }

    private void pushUnread(UUID userId) {
        try {
            pushService.pushUnread(userId, noticeService.unreadCount(userId));
        } catch (Exception ex) {
            log.debug("推送未读数失败 user={}", userId, ex);
        }
    }

    private UUID currentUserId(WebSocketSession session) {
        Object userId = session.getAttributes().get("userId");
        if (userId == null) {
            return null;
        }
        try {
            return UUID.fromString(String.valueOf(userId));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private ObjectNode envelope(String type, JsonNode data) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", type);
        node.set("data", data == null ? objectMapper.createObjectNode() : data);
        return node;
    }

    private void sendJson(WebSocketSession session, ObjectNode node) throws Exception {
        if (session.isOpen()) {
            synchronized (session) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(node)));
            }
        }
    }

    private void closeQuietly(WebSocketSession session) {
        try {
            session.close(CloseStatus.NOT_ACCEPTABLE);
        } catch (Exception ignored) {
            // no-op
        }
    }
}
