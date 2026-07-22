package com.somirk.platform.core.auth.support;

import com.somirk.platform.shared.api.ApiExceptions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import org.springframework.stereotype.Component;

@Component
public class PasswordPolicySupport {
    private final SysConfigGroupMapper configGroupMapper;
    private final ObjectMapper objectMapper;

    public PasswordPolicySupport(SysConfigGroupMapper configGroupMapper, ObjectMapper objectMapper) {
        this.configGroupMapper = configGroupMapper;
        this.objectMapper = objectMapper;
    }

    public void validate(String password) {
        if (password == null || password.isBlank()) {
            throw ApiExceptions.conflict("密码不能为空");
        }
        JsonNode node = readPasswordConfig();
        int minLength = node.path("minLength").asInt(6);
        int maxLength = node.path("maxLength").asInt(20);
        if (password.length() < minLength || password.length() > maxLength) {
            throw ApiExceptions.badRequest("密码长度需为 " + minLength + "-" + maxLength + " 位");
        }
        if (node.path("requireUppercase").asBoolean(false) && !password.matches(".*[A-Z].*")) {
            throw ApiExceptions.badRequest("密码必须包含大写字母");
        }
        if (node.path("requireLowercase").asBoolean(false) && !password.matches(".*[a-z].*")) {
            throw ApiExceptions.badRequest("密码必须包含小写字母");
        }
        if (node.path("requireNumber").asBoolean(true) && !password.matches(".*\\d.*")) {
            throw ApiExceptions.badRequest("密码必须包含数字");
        }
        if (node.path("requireSpecial").asBoolean(false) && !password.matches(".*[^A-Za-z0-9].*")) {
            throw ApiExceptions.badRequest("密码必须包含特殊字符");
        }
    }

    private JsonNode readPasswordConfig() {
        var row = configGroupMapper.selectOneById("password");
        if (row == null || row.getConfigValue() == null || row.getConfigValue().isBlank()) {
            return emptyNode();
        }
        try {
            return objectMapper.readTree(row.getConfigValue());
        } catch (Exception ignored) {
            return emptyNode();
        }
    }

    private JsonNode emptyNode() {
        try {
            return objectMapper.readTree("{}");
        } catch (Exception e) {
            throw ApiExceptions.conflict("JSON 节点初始化失败");
        }
    }
}
