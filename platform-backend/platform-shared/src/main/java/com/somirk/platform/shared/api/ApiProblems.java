package com.somirk.platform.shared.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/**
 * 统一构建 RFC 9457 ProblemDetail，保证 traceId 与 code 字段一致。
 */
public final class ApiProblems {
    private ApiProblems() {
    }

    public static ProblemDetail of(ErrorCode errorCode) {
        return of(errorCode, errorCode.title());
    }

    public static ProblemDetail of(ErrorCode errorCode, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(errorCode.status(), detail);
        problem.setTitle(errorCode.title());
        enrich(problem, errorCode.code());
        return problem;
    }

    public static ProblemDetail of(HttpStatus status, String title, String detail) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        enrich(problem, null);
        return problem;
    }

    public static ProblemDetail of(HttpStatus status, String title, String detail, String code) {
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        enrich(problem, code);
        return problem;
    }

    private static void enrich(ProblemDetail problem, String code) {
        problem.setProperty("traceId", TraceId.current());
        if (code != null && !code.isBlank()) {
            problem.setProperty("code", code);
        }
    }
}
