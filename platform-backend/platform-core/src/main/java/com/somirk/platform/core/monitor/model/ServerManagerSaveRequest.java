package com.somirk.platform.core.monitor.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ServerManagerSaveRequest(
        @NotBlank(message = "服务器名称不能为空")
        String name,
        @NotBlank(message = "主机地址不能为空")
        String host,
        @NotNull(message = "端口不能为空")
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
