package com.somirk.platform.core.monitor.model;

public record ServerTestConnectionRequest(
        String host,
        Integer port,
        String username,
        Integer authType,
        String password,
        String privateKey,
        String passphrase) {
}
