package com.somirk.platform.core.monitor.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ServerTestConnectionRequest(
        @NotBlank(message = "主机地址不能为空") String host,
        @NotNull(message = "端口不能为空") Integer port,
        String username,
        @NotNull(message = "认证方式不能为空") Integer authType,
        String password,
        String privateKey,
        String passphrase) {
}

