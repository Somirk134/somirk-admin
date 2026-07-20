package com.somirk.platform.core.security;

import com.somirk.platform.shared.api.TraceId;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalidArgument(IllegalArgumentException exception) {
        var detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        detail.setTitle("请求参数无效");
        detail.setProperty("traceId", TraceId.current());
        return detail;
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail invalidState(IllegalStateException exception) {
        var detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        detail.setTitle("当前状态不允许该操作");
        detail.setProperty("traceId", TraceId.current());
        return detail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validationFailed(MethodArgumentNotValidException exception) {
        var message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("请求参数无效");
        var detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
        detail.setTitle("请求参数无效");
        detail.setProperty("traceId", TraceId.current());
        return detail;
    }

    @ExceptionHandler(DataAccessException.class)
    ProblemDetail dataAccessFailed(DataAccessException exception) {
        var root = exception.getMostSpecificCause();
        var message = root.getMessage() == null || root.getMessage().isBlank()
                ? "数据库操作失败"
                : root.getMessage();
        var detail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, message);
        detail.setTitle("数据保存失败");
        detail.setProperty("traceId", TraceId.current());
        return detail;
    }
}

