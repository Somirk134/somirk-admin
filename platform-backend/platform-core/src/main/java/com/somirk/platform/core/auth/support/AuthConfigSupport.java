package com.somirk.platform.core.auth.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.somirk.platform.core.auth.model.RegisterConfig;
import com.somirk.platform.core.system.mapper.SysConfigMapper;
import org.springframework.stereotype.Component;

@Component
public class AuthConfigSupport {
    private final SysConfigMapper configMapper;
    private final ObjectMapper objectMapper;

    public AuthConfigSupport(SysConfigMapper configMapper, ObjectMapper objectMapper) {
        this.configMapper = configMapper;
        this.objectMapper = objectMapper;
    }

    public RegisterConfig registerConfig() {
        var row = configMapper.selectOneByQuery(QueryWrapper.create().where("config_key = ?", "auth.register"));
        if (row == null || row.getConfigValue() == null || row.getConfigValue().isBlank()) {
            return RegisterConfig.defaults();
        }
        try {
            JsonNode node = objectMapper.readTree(row.getConfigValue());
            return new RegisterConfig(
                    node.path("enabled").asBoolean(true),
                    node.path("needAudit").asBoolean(true),
                    node.path("defaultRole").asText("user"));
        } catch (Exception ignored) {
            return RegisterConfig.defaults();
        }
    }
}
