package com.somirk.platform.shared.api;

import org.springframework.http.HttpStatus;

/**
 * 机器可读的业务错误码，映射到 HTTP 状态与默认文案。
 */
public enum ErrorCode {
    BAD_REQUEST("COMMON_400", HttpStatus.BAD_REQUEST, "请求参数无效"),
    CONFLICT("COMMON_409", HttpStatus.CONFLICT, "当前状态不允许该操作"),
    UNAUTHORIZED("AUTH_401", HttpStatus.UNAUTHORIZED, "未登录"),
    FORBIDDEN("AUTH_403", HttpStatus.FORBIDDEN, "权限不足"),
    NOT_FOUND("COMMON_404", HttpStatus.NOT_FOUND, "资源不存在"),
    LOGIN_FAILED("AUTH_LOGIN_FAILED", HttpStatus.UNAUTHORIZED, "登录失败"),
    DATA_ACCESS("DATA_500", HttpStatus.INTERNAL_SERVER_ERROR, "数据保存失败"),
    INTERNAL("COMMON_500", HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误");

    private final String code;
    private final HttpStatus status;
    private final String title;

    ErrorCode(String code, HttpStatus status, String title) {
        this.code = code;
        this.status = status;
        this.title = title;
    }

    public String code() {
        return code;
    }

    public HttpStatus status() {
        return status;
    }

    public String title() {
        return title;
    }
}
