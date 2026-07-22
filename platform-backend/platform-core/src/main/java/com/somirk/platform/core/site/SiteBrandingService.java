package com.somirk.platform.core.site;

import com.somirk.platform.shared.api.ApiExceptions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.somirk.platform.core.configgroup.mapper.SysConfigGroupMapper;
import com.somirk.platform.core.site.model.SiteBrandingView;
import org.springframework.stereotype.Service;

@Service
public class SiteBrandingService {
    private final SysConfigGroupMapper configGroupMapper;
    private final ObjectMapper objectMapper;

    public SiteBrandingService(SysConfigGroupMapper configGroupMapper, ObjectMapper objectMapper) {
        this.configGroupMapper = configGroupMapper;
        this.objectMapper = objectMapper;
    }

    public SiteBrandingView branding() {
        JsonNode system = readGroup("system");
        JsonNode security = readGroup("security");
        return new SiteBrandingView(
                text(system, "siteName", "Somirk Admin"),
                text(system, "siteDescription", "个人开发者后台脚手架"),
                text(system, "siteLogo", ""),
                text(system, "copyright", "© Somirk"),
                text(system, "icp", ""),
                system.path("watermarkEnabled").asBoolean(false),
                text(system, "watermarkType", "username"),
                text(system, "watermarkCustomText", ""),
                system.path("watermarkOpacity").asDouble(0.1),
                security.path("disableDevtool").asBoolean(false));
    }

    private JsonNode readGroup(String code) {
        var row = configGroupMapper.selectOneById(code);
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

    private static String text(JsonNode node, String field, String fallback) {
        String value = node.path(field).asString(null);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }
}
