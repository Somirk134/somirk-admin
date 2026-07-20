package com.somirk.platform.core.monitor.model;

public record ServerManagerSaveRequest(
        String name,
        String host,
        Integer port,
        String username,
        Integer authType,
        String password,
        String privateKey,
        String passphrase,
        String description,
        Integer status,
        Integer sort) {
}
