package com.somirk.platform.core.security;

import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class ApiResponseBodyAdviceTest {
    private final ApiResponseBodyAdvice advice = new ApiResponseBodyAdvice();

    @BeforeEach
    void setUp() {
        MDC.put("traceId", "test-trace");
    }

    @Test
    void wrapsApiV1Payload() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/v1/session");
        var response = new MockHttpServletResponse();
        var method = ApiResponseBodyAdviceTest.class.getDeclaredMethod("sample");
        var parameter = new MethodParameter(method, -1);
        var body = advice.beforeBodyWrite(
                Map.of("message", "hello"),
                parameter,
                MediaType.APPLICATION_JSON,
                StringHttpMessageConverter.class,
                new ServletServerHttpRequest(request),
                new org.springframework.http.server.ServletServerHttpResponse(response));
        assertInstanceOf(ApiResponse.class, body);
        assertEquals(Map.of("message", "hello"), ((ApiResponse<?>) body).data());
        assertEquals("test-trace", ((ApiResponse<?>) body).traceId());
    }

    @Test
    void skipsPaymentNotifyString() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/v1/payments/notify/alipay");
        var response = new MockHttpServletResponse();
        var method = ApiResponseBodyAdviceTest.class.getDeclaredMethod("sample");
        var parameter = new MethodParameter(method, -1);
        var body = advice.beforeBodyWrite(
                "success",
                parameter,
                MediaType.TEXT_PLAIN,
                StringHttpMessageConverter.class,
                new ServletServerHttpRequest(request),
                new org.springframework.http.server.ServletServerHttpResponse(response));
        assertSame("success", body);
    }

    private static String sample() {
        return "sample";
    }
}
