package com.somirk.platform.core.auth.support;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.auth.model.LoginConfig;
import com.somirk.platform.core.auth.model.RegisterConfig;
import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import com.somirk.platform.core.system.mapper.SysConfigMapper;
import org.springframework.stereotype.Component;

@Component
public class AuthConfigSupport {
    private final SysConfigMapper configMapper;
    private final SysConfigGroupMapper configGroupMapper;
    private final ObjectMapper objectMapper;

    public AuthConfigSupport(
            SysConfigMapper configMapper,
            SysConfigGroupMapper configGroupMapper,
            ObjectMapper objectMapper) {
        this.configMapper = configMapper;
        this.configGroupMapper = configGroupMapper;
        this.objectMapper = objectMapper;
    }

    public RegisterConfig registerConfig() {
        JsonNode node = readConfig("register", "auth.register");
        if (node == null) {
            return RegisterConfig.defaults();
        }
        try {
            return new RegisterConfig(
                    node.path("enabled").asBoolean(true),
                    node.path("needAudit").asBoolean(true),
                    text(node, "defaultRole", "user"));
        } catch (Exception ignored) {
            return RegisterConfig.defaults();
        }
    }

    public LoginConfig loginConfig() {
        JsonNode node = readConfig("login", "auth.login");
        if (node == null) {
            return LoginConfig.defaults();
        }
        try {
            return new LoginConfig(
                    node.path("captchaEnabled").asBoolean(true),
                    text(node, "captchaType", "image"),
                    node.path("maxRetryCount").asInt(5),
                    node.path("lockTime").asInt(30),
                    node.path("rememberMe").asBoolean(true));
        } catch (Exception ignored) {
            return LoginConfig.defaults();
        }
    }

    private JsonNode readConfig(String groupCode, String configKey) {
        var group = configGroupMapper.selectOneById(groupCode);
        if (group != null && group.getConfigValue() != null && !group.getConfigValue().isBlank()) {
            try {
                return objectMapper.readTree(group.getConfigValue());
            } catch (Exception ignored) {
                // fall through
            }
        }
        var row = configMapper.selectOneByQuery(QueryWrapper.create().where("config_key = ?", configKey));
        if (row == null || row.getConfigValue() == null || row.getConfigValue().isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(row.getConfigValue());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String text(JsonNode node, String field, String fallback) {
        String value = node.path(field).asString(null);
        return value == null || value.isBlank() ? fallback : value;
    }
}
