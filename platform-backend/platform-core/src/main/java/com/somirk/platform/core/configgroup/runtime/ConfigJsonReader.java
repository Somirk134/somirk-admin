package com.somirk.platform.core.configgroup.runtime;

import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class ConfigJsonReader {
    private final ConfigCacheService cacheService;
    private final ObjectMapper objectMapper;

    public ConfigJsonReader(ConfigCacheService cacheService, ObjectMapper objectMapper) {
        this.cacheService = cacheService;
        this.objectMapper = objectMapper;
    }

    public JsonNode read(String groupCode) {
        String json = cacheService.getCached(groupCode)
                .orElseGet(() -> cacheService.loadFresh(groupCode));
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception ignored) {
            return null;
        }
    }

    public boolean bool(String group, String field, boolean def) {
        JsonNode node = read(group);
        if (node == null) {
            return def;
        }
        return node.path(field).asBoolean(def);
    }

    public String text(String group, String field, String def) {
        JsonNode node = read(group);
        if (node == null) {
            return def;
        }
        String value = node.path(field).asString(null);
        return value == null || value.isBlank() ? def : value;
    }

    public int intVal(String group, String field, int def) {
        JsonNode node = read(group);
        if (node == null) {
            return def;
        }
        return node.path(field).asInt(def);
    }
}
