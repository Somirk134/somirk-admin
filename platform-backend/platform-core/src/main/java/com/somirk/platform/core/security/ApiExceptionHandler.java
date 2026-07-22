package com.somirk.platform.core.security;

import com.somirk.platform.shared.api.ApiProblems;
import com.somirk.platform.shared.api.BusinessException;
import com.somirk.platform.shared.api.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    ProblemDetail businessFailed(BusinessException exception) {
        if (exception.getCause() != null) {
            log.error("业务异常: {}", exception.getMessage(), exception);
        }
        return ApiProblems.of(exception.errorCode(), exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalidArgument(IllegalArgumentException exception) {
        return ApiProblems.of(ErrorCode.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail invalidState(IllegalStateException exception) {
        return ApiProblems.of(ErrorCode.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validationFailed(MethodArgumentNotValidException exception) {
        var message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse(ErrorCode.BAD_REQUEST.title());
        return ApiProblems.of(ErrorCode.BAD_REQUEST, message);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    ProblemDetail requestInvalid(Exception exception) {
        var message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = ErrorCode.BAD_REQUEST.title();
        }
        return ApiProblems.of(ErrorCode.BAD_REQUEST, message);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail accessDenied(AccessDeniedException exception) {
        var message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = ErrorCode.FORBIDDEN.title();
        }
        return ApiProblems.of(ErrorCode.FORBIDDEN, message);
    }

    @ExceptionHandler(DataAccessException.class)
    ProblemDetail dataAccessFailed(DataAccessException exception) {
        log.error("数据库操作失败", exception);
        return ApiProblems.of(ErrorCode.DATA_ACCESS, ErrorCode.DATA_ACCESS.title());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail internalError(Exception exception, HttpServletRequest request) {
        log.error("未处理异常: {} {}", request.getMethod(), request.getRequestURI(), exception);
        return ApiProblems.of(ErrorCode.INTERNAL, ErrorCode.INTERNAL.title());
    }
}
