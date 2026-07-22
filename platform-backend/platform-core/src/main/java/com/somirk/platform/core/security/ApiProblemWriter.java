package com.somirk.platform.core.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.somirk.platform.shared.api.ApiProblems;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.ErrorCode;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 统一将 ApiResponse / ProblemDetail 序列化写入 HttpServletResponse，
 * 供 Security 过滤器、登录处理器等非 Controller 路径复用。
 */
@Component
public class ApiProblemWriter {
    private final ObjectMapper objectMapper;

    public ApiProblemWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void writeProblem(HttpServletResponse response, ErrorCode errorCode, String detail) throws IOException {
        writeProblem(response, ApiProblems.of(errorCode, detail));
    }

    public void writeProblem(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        writeJson(response, problem);
    }

    public void writeSuccess(HttpServletResponse response, Object data) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        writeJson(response, ApiResponse.ok(data, TraceId.current()));
    }

    private void writeJson(HttpServletResponse response, Object body) throws IOException {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }

    public static int statusCode(ErrorCode errorCode) {
        return errorCode.status().value();
    }

    public static HttpStatus httpStatus(ErrorCode errorCode) {
        return errorCode.status();
    }
}
