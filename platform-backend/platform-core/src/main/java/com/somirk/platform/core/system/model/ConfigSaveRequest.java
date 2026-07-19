package com.somirk.platform.core.system.model;

public record ConfigSaveRequest(String configKey, String configValue, String name, String remark) {
}
