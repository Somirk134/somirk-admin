package com.somirk.platform.core.message.websocket;

import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.UUID;

@Service
public class MessagePushService {
    private final ObjectMapper objectMapper;
    private final MessageWebSocketRegistry registry;

    public MessagePushService(ObjectMapper objectMapper, MessageWebSocketRegistry registry) {
        this.objectMapper = objectMapper;
        this.registry = registry;
    }

    public void pushUnread(UUID userId, long count) {
        try {
            ObjectNode data = objectMapper.createObjectNode().put("count", count);
            registry.sendToUser(userId, objectMapper.writeValueAsString(envelope("unread", data)));
        } catch (Exception ignored) {
            // no-op
        }
    }

    public void pushNotice(UUID userId, Object data) {
        try {
            ObjectNode node = objectMapper.valueToTree(data);
            registry.sendToUser(userId, objectMapper.writeValueAsString(envelope("notice", node)));
        } catch (Exception ignored) {
            // no-op
        }
    }

    public void pushChat(UUID userId, Object data) {
        try {
            ObjectNode node = objectMapper.valueToTree(data);
            registry.sendToUser(userId, objectMapper.writeValueAsString(envelope("chat", node)));
        } catch (Exception ignored) {
            // no-op
        }
    }

    public void pushGroupChat(UUID userId, Object data) {
        try {
            ObjectNode node = objectMapper.valueToTree(data);
            registry.sendToUser(userId, objectMapper.writeValueAsString(envelope("groupChat", node)));
        } catch (Exception ignored) {
            // no-op
        }
    }

    private ObjectNode envelope(String type, ObjectNode data) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("type", type);
        node.set("data", data == null ? objectMapper.createObjectNode() : data);
        return node;
    }
}
