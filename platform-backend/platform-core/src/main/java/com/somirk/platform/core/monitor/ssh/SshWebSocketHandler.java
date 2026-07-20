package com.somirk.platform.core.monitor.ssh;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.somirk.platform.core.monitor.entity.SysServer;
import com.somirk.platform.core.monitor.service.ServerManagerService;
import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.channel.ChannelShell;
import org.apache.sshd.client.session.ClientSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SshWebSocketHandler extends TextWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(SshWebSocketHandler.class);

    private final ServerManagerService serverManagerService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, SshSessionInfo> sshSessions = new ConcurrentHashMap<>();

    public SshWebSocketHandler(ServerManagerService serverManagerService) {
        this.serverManagerService = serverManagerService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("SSH WebSocket 连接建立: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonNode json = objectMapper.readTree(message.getPayload());
        String type = json.has("type") ? json.get("type").asText() : "";
        switch (type) {
            case "connect" -> handleConnect(session, json);
            case "data" -> handleData(session, json);
            case "resize" -> handleResize(session, json);
            default -> log.warn("未知 SSH 消息类型: {}", type);
        }
    }

    private void handleConnect(WebSocketSession session, JsonNode json) {
        String serverId = json.has("serverId") ? json.get("serverId").asText(null) : null;
        if (!StringUtils.hasText(serverId)) {
            sendError(session, "服务器ID不能为空");
            return;
        }

        SysServer server;
        try {
            server = serverManagerService.requireServer(UUID.fromString(serverId));
        } catch (Exception ex) {
            sendError(session, "服务器不存在");
            return;
        }
        if (server.getStatus() != 1) {
            sendError(session, "服务器已禁用");
            return;
        }

        int cols = json.has("cols") ? json.get("cols").asInt(80) : 80;
        int rows = json.has("rows") ? json.get("rows").asInt(24) : 24;

        try {
            SshClient client = SshClient.setUpDefaultClient();
            client.start();

            ClientSession sshSession = client.connect(server.getUsername(), server.getHost(), server.getPort())
                    .verify(Duration.ofSeconds(10))
                    .getSession();

            if (server.getAuthType() == 1 && StringUtils.hasText(server.getPassword())) {
                sshSession.addPasswordIdentity(server.getPassword());
            }

            sshSession.auth().verify(Duration.ofSeconds(10));
            if (!sshSession.isAuthenticated()) {
                sendError(session, "SSH认证失败");
                client.stop();
                return;
            }

            ChannelShell channel = sshSession.createShellChannel();
            channel.setPtyType("xterm-256color");
            channel.setPtyColumns(cols);
            channel.setPtyLines(rows);
            channel.open().verify(Duration.ofSeconds(10));

            InputStream inputStream = channel.getInvertedOut();
            OutputStream outputStream = channel.getInvertedIn();

            SshSessionInfo info = new SshSessionInfo();
            info.client = client;
            info.session = sshSession;
            info.channel = channel;
            info.inputStream = inputStream;
            info.outputStream = outputStream;
            sshSessions.put(session.getId(), info);

            Thread readThread = new Thread(() -> readFromSsh(session, inputStream), "ssh-read-" + session.getId());
            readThread.setDaemon(true);
            readThread.start();
            info.readThread = readThread;

            serverManagerService.touchLastConnect(server.getId());
            sendMessage(session, "{\"type\":\"connected\"}");
            log.info("SSH连接成功: {} -> {}@{}:{}", session.getId(), server.getUsername(), server.getHost(), server.getPort());
        } catch (Exception ex) {
            log.error("SSH连接失败: {}", ex.getMessage());
            sendError(session, "SSH连接失败: " + ex.getMessage());
        }
    }

    private void handleData(WebSocketSession session, JsonNode json) {
        SshSessionInfo info = sshSessions.get(session.getId());
        if (info == null || info.outputStream == null) {
            return;
        }
        String data = json.has("data") ? json.get("data").asText("") : "";
        try {
            info.outputStream.write(data.getBytes(StandardCharsets.UTF_8));
            info.outputStream.flush();
        } catch (IOException ex) {
            log.error("写入SSH数据失败: {}", ex.getMessage());
        }
    }

    private void handleResize(WebSocketSession session, JsonNode json) {
        SshSessionInfo info = sshSessions.get(session.getId());
        if (info == null || info.channel == null) {
            return;
        }
        int cols = json.has("cols") ? json.get("cols").asInt(80) : 80;
        int rows = json.has("rows") ? json.get("rows").asInt(24) : 24;
        try {
            info.channel.sendWindowChange(cols, rows);
        } catch (IOException ex) {
            log.error("调整终端大小失败: {}", ex.getMessage());
        }
    }

    private void readFromSsh(WebSocketSession session, InputStream inputStream) {
        byte[] buffer = new byte[1024];
        try {
            int len;
            while ((len = inputStream.read(buffer)) != -1) {
                if (!session.isOpen()) {
                    break;
                }
                String data = new String(buffer, 0, len, StandardCharsets.UTF_8);
                String jsonMsg = objectMapper.writeValueAsString(Map.of("type", "data", "data", data));
                synchronized (session) {
                    session.sendMessage(new TextMessage(jsonMsg));
                }
            }
        } catch (Exception ex) {
            if (session.isOpen()) {
                log.error("读取SSH数据失败: {}", ex.getMessage());
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("SSH WebSocket 连接关闭: {}", session.getId());
        closeSshSession(session.getId());
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("SSH WebSocket 传输错误: {}", exception.getMessage());
        closeSshSession(session.getId());
    }

    private void closeSshSession(String sessionId) {
        SshSessionInfo info = sshSessions.remove(sessionId);
        if (info == null) {
            return;
        }
        try {
            if (info.channel != null) {
                info.channel.close();
            }
            if (info.session != null) {
                info.session.close();
            }
            if (info.client != null) {
                info.client.stop();
            }
        } catch (Exception ex) {
            log.error("关闭SSH会话失败: {}", ex.getMessage());
        }
    }

    private void sendMessage(WebSocketSession session, String message) {
        try {
            if (session.isOpen()) {
                synchronized (session) {
                    session.sendMessage(new TextMessage(message));
                }
            }
        } catch (IOException ex) {
            log.error("发送WebSocket消息失败: {}", ex.getMessage());
        }
    }

    private void sendError(WebSocketSession session, String error) {
        try {
            sendMessage(session, objectMapper.writeValueAsString(Map.of("type", "error", "message", error)));
        } catch (Exception ex) {
            log.error("发送错误消息失败: {}", ex.getMessage());
        }
    }

    private static class SshSessionInfo {
        SshClient client;
        ClientSession session;
        ChannelShell channel;
        InputStream inputStream;
        OutputStream outputStream;
        Thread readThread;
    }
}
