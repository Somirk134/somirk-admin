package com.somirk.platform.core.security;

import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.Set;

@RestControllerAdvice
public class ApiResponseBodyAdvice implements ResponseBodyAdvice<Object> {
    private static final Set<String> RAW_RESPONSE_PREFIXES = Set.of(
            "/api/v1/payments/notify/",
            "/api/v1/auth/oauth/");

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body instanceof ApiResponse || body instanceof ProblemDetail) {
            return body;
        }
        if (body instanceof String || body instanceof byte[]) {
            return body;
        }
        var path = request.getURI().getPath();
        if (isRawResponsePath(path) && !(body instanceof ApiResponse)) {
            return body;
        }
        if (path.startsWith("/api/v1/")) {
            return ApiResponse.ok(body, TraceId.current());
        }
        return body;
    }

    private static boolean isRawResponsePath(String path) {
        for (var prefix : RAW_RESPONSE_PREFIXES) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
