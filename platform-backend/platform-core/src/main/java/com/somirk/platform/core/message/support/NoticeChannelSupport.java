package com.somirk.platform.core.message.support;

import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import com.somirk.platform.core.message.model.NoticeChannelOptionView;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

@Component
public class NoticeChannelSupport {
    private final SysConfigGroupMapper configGroupMapper;
    private final ObjectMapper objectMapper;

    public NoticeChannelSupport(SysConfigGroupMapper configGroupMapper, ObjectMapper objectMapper) {
        this.configGroupMapper = configGroupMapper;
        this.objectMapper = objectMapper;
    }

    public List<NoticeChannelOptionView> channelOptions() {
        boolean emailEnabled = isChannelEnabled("email");
        boolean dingtalkEnabled = isChannelEnabled("dingtalk");
        boolean feishuEnabled = isChannelEnabled("feishu");
        boolean wechatWorkEnabled = isChannelEnabled("wechat_work");

        var options = new ArrayList<NoticeChannelOptionView>();
        options.add(new NoticeChannelOptionView("station", "站内信", true));
        options.add(new NoticeChannelOptionView("email", "邮件", emailEnabled));
        options.add(new NoticeChannelOptionView("dingtalk", "钉钉", dingtalkEnabled));
        options.add(new NoticeChannelOptionView("feishu", "飞书", feishuEnabled));
        options.add(new NoticeChannelOptionView("wechat_work", "企业微信", wechatWorkEnabled));
        return options;
    }

    public boolean isChannelEnabled(String channel) {
        if (channel == null || channel.isBlank() || "station".equals(channel)) {
            return true;
        }
        if ("email".equals(channel)) {
            return readEmailEnabled();
        }
        if ("dingtalk".equals(channel) || "feishu".equals(channel) || "wechat_work".equals(channel)) {
            return hasPushToken(channel);
        }
        return false;
    }

    public List<String> defaultChannels(List<String> channels) {
        if (channels == null || channels.isEmpty()) {
            return List.of("station");
        }
        return channels.stream().filter(item -> item != null && !item.isBlank()).distinct().toList();
    }

    public List<String> readJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public String writeJsonArray(List<String> values) {
        try {
            return objectMapper.writeValueAsString(values == null ? List.of() : values);
        } catch (Exception e) {
            return "[]";
        }
    }

    private boolean readEmailEnabled() {
        var emailRow = configGroupMapper.selectOneById("email");
        if (emailRow == null || emailRow.getConfigValue() == null || emailRow.getConfigValue().isBlank()) {
            return false;
        }
        try {
            JsonNode node = objectMapper.readTree(emailRow.getConfigValue());
            return node.path("enabled").asBoolean(false);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasPushToken(String channel) {
        var pushRow = configGroupMapper.selectOneById("push");
        if (pushRow == null || pushRow.getConfigValue() == null || pushRow.getConfigValue().isBlank()) {
            return false;
        }
        try {
            JsonNode node = objectMapper.readTree(pushRow.getConfigValue());
            return hasTokenId(node.path(channel));
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean hasTokenId(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return false;
        }
        String tokenId = node.path("tokenId").asString("");
        return tokenId != null && !tokenId.isBlank();
    }
}
