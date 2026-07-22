package com.somirk.platform.core.integration.push;

import com.somirk.platform.shared.api.ApiExceptions;

import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

@Service
public class PushWebhookService {
    private static final Logger log = LoggerFactory.getLogger(PushWebhookService.class);

    private final ConfigJsonReader configReader;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public PushWebhookService(ConfigJsonReader configReader, ObjectMapper objectMapper) {
        this.configReader = configReader;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public void send(String channel, String title, String content) {
        String normalized = channel == null ? "" : channel.trim().toLowerCase();
        JsonNode channelConfig = requireChannelConfig(normalized);
        String webhookUrl = text(channelConfig, "tokenId");
        if (webhookUrl.isBlank()) {
            throw ApiExceptions.conflict(pushChannelName(normalized) + " Webhook 地址未配置");
        }

        String body = buildBody(normalized, title, content);
        String requestUrl = buildRequestUrl(normalized, webhookUrl, text(channelConfig, "signName"));
        postJson(requestUrl, body, pushChannelName(normalized));
    }

    private JsonNode requireChannelConfig(String channel) {
        JsonNode config = configReader.read("push");
        if (config == null) {
            throw ApiExceptions.conflict("请先配置并保存推送参数");
        }
        JsonNode channelConfig = config.path(channel);
        if (channelConfig.isMissingNode() || channelConfig.isNull()) {
            throw ApiExceptions.conflict("未找到 " + pushChannelName(channel) + " 推送配置");
        }
        return channelConfig;
    }

    private String buildBody(String channel, String title, String content) {
        String message = composeMessage(title, content);
        try {
            return switch (channel) {
                case "dingtalk" -> objectMapper.writeValueAsString(Map.of(
                        "msgtype", "text",
                        "text", Map.of("content", message)));
                case "feishu" -> objectMapper.writeValueAsString(Map.of(
                        "msg_type", "text",
                        "content", Map.of("text", message)));
                case "wechat_work" -> objectMapper.writeValueAsString(Map.of(
                        "msgtype", "text",
                        "text", Map.of("content", message)));
                default -> throw ApiExceptions.badRequest("不支持的推送渠道：" + channel);
            };
        } catch (Exception e) {
            throw ApiExceptions.conflict("推送消息构建失败：" + e.getMessage(), e);
        }
    }

    private String buildRequestUrl(String channel, String webhookUrl, String secret) {
        if (!"dingtalk".equals(channel) || secret.isBlank() || !secret.startsWith("SEC")) {
            return webhookUrl;
        }
        long timestamp = System.currentTimeMillis();
        String sign = dingTalkSign(timestamp, secret);
        String separator = webhookUrl.contains("?") ? "&" : "?";
        return webhookUrl + separator
                + "timestamp=" + timestamp
                + "&sign=" + URLEncoder.encode(sign, StandardCharsets.UTF_8);
    }

    private void postJson(String url, String body, String channelName) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw ApiExceptions.conflict(channelName + " 推送失败，HTTP " + response.statusCode()
                        + "：" + response.body());
            }
            if (!isWebhookSuccess(response.body())) {
                throw ApiExceptions.conflict(channelName + " 推送失败：" + response.body());
            }
            log.info("{} 推送成功", channelName);
        } catch (com.somirk.platform.shared.api.BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("{} 推送异常: {}", channelName, e.getMessage());
            throw ApiExceptions.conflict(channelName + " 推送失败：" + e.getMessage(), e);
        }
    }

    private boolean isWebhookSuccess(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return true;
        }
        try {
            JsonNode node = objectMapper.readTree(responseBody);
            if (node.has("errcode")) {
                return node.path("errcode").asInt(-1) == 0;
            }
            if (node.has("code")) {
                return node.path("code").asInt(-1) == 0;
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    private static String composeMessage(String title, String content) {
        String safeTitle = title == null ? "" : title.trim();
        String safeContent = content == null ? "" : content.trim();
        if (safeTitle.isBlank()) {
            return safeContent;
        }
        if (safeContent.isBlank()) {
            return safeTitle;
        }
        return safeTitle + "\n" + safeContent;
    }

    private static String dingTalkSign(long timestamp, String secret) {
        try {
            String stringToSign = timestamp + "\n" + secret;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signData = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signData);
        } catch (Exception e) {
            throw ApiExceptions.conflict("钉钉签名计算失败：" + e.getMessage(), e);
        }
    }

    private static String pushChannelName(String channel) {
        return switch (channel) {
            case "dingtalk" -> "钉钉";
            case "feishu" -> "飞书";
            case "wechat_work" -> "企业微信";
            default -> channel;
        };
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asString("");
        return value == null ? "" : value.trim();
    }
}
