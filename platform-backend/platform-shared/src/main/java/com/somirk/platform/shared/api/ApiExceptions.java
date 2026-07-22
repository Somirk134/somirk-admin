package com.somirk.platform.shared.api;

/**
 * 业务异常快捷工厂。
 */
public final class ApiExceptions {
    private ApiExceptions() {
    }

    public static BusinessException notFound(String detail) {
        return new BusinessException(ErrorCode.NOT_FOUND, detail);
    }

    public static BusinessException notFound(String detail, Throwable cause) {
        return new BusinessException(ErrorCode.NOT_FOUND, detail, cause);
    }

    public static BusinessException badRequest(String detail) {
        return new BusinessException(ErrorCode.BAD_REQUEST, detail);
    }

    public static BusinessException badRequest(String detail, Throwable cause) {
        return new BusinessException(ErrorCode.BAD_REQUEST, detail, cause);
    }

    public static BusinessException conflict(String detail) {
        return new BusinessException(ErrorCode.CONFLICT, detail);
    }

    public static BusinessException conflict(String detail, Throwable cause) {
        return new BusinessException(ErrorCode.CONFLICT, detail, cause);
    }

    public static BusinessException forbidden(String detail) {
        return new BusinessException(ErrorCode.FORBIDDEN, detail);
    }

    public static BusinessException forbidden(String detail, Throwable cause) {
        return new BusinessException(ErrorCode.FORBIDDEN, detail, cause);
    }

    public static BusinessException unauthorized(String detail) {
        return new BusinessException(ErrorCode.UNAUTHORIZED, detail);
    }

    public static BusinessException unauthorized(String detail, Throwable cause) {
        return new BusinessException(ErrorCode.UNAUTHORIZED, detail, cause);
    }

    public static BusinessException internal(String detail) {
        return new BusinessException(ErrorCode.INTERNAL, detail);
    }

    public static BusinessException internal(String detail, Throwable cause) {
        return new BusinessException(ErrorCode.INTERNAL, detail, cause);
    }
}
