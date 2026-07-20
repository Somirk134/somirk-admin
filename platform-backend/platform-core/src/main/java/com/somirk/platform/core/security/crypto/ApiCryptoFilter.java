package com.somirk.platform.core.security.crypto;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ApiCryptoFilter extends OncePerRequestFilter {
    public static final String SESSION_KEY_HEADER = "X-Crypto-Key";
    private static final Logger log = LoggerFactory.getLogger(ApiCryptoFilter.class);

    private final ApiCryptoService cryptoService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ApiCryptoFilter(ApiCryptoService cryptoService) {
        this.cryptoService = cryptoService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/api/v1/auth/")
                || path.startsWith("/api/v1/session/csrf")
                || path.startsWith("/api/v1/session/crypto-material")
                || path.startsWith("/api/v1/site/")
                || path.startsWith("/uploads/")
                || path.startsWith("/api/v1/payments/notify/")
                || path.startsWith("/api/v1/files/upload")
                || path.startsWith("/ws/")
                || path.startsWith("/druid/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!cryptoService.encryptEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        boolean force = "1".equals(request.getHeader("X-Encrypt")) || cryptoService.globalScope();
        byte[] sharedAes = cryptoService.sharedAesKeyOrNull();
        byte[] sessionAes = unwrapSessionKey(request);
        byte[] requestAes = sharedAes != null ? sharedAes : sessionAes;

        HttpServletRequest effectiveRequest = request;
        if (force && isJson(request) && ("POST".equalsIgnoreCase(request.getMethod())
                || "PUT".equalsIgnoreCase(request.getMethod())
                || "PATCH".equalsIgnoreCase(request.getMethod()))) {
            byte[] raw = request.getInputStream().readAllBytes();
            byte[] bodyBytes = raw;
            if (raw.length > 0) {
                String body = new String(raw, StandardCharsets.UTF_8);
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> map = objectMapper.readValue(body, Map.class);
                    if (Boolean.TRUE.equals(map.get("encrypted")) && map.get("data") != null && requestAes != null) {
                        bodyBytes = cryptoService.decryptAesBase64(requestAes, String.valueOf(map.get("data")))
                                .getBytes(StandardCharsets.UTF_8);
                    } else {
                        Object key = map.get("key");
                        Object data = map.get("data");
                        if (key != null && data != null) {
                            String plain = cryptoService.decryptPayload(String.valueOf(key), String.valueOf(data));
                            bodyBytes = plain.getBytes(StandardCharsets.UTF_8);
                        }
                    }
                } catch (Exception ignored) {
                    // 非加密明文 JSON：原样透传
                }
            }
            effectiveRequest = new CachedBodyRequest(request, bodyBytes);
        }

        ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
        filterChain.doFilter(effectiveRequest, wrapped);

        int status = wrapped.getStatus();
        if (force && status >= 200 && status < 300 && isEncryptableResponse(wrapped)) {
            byte[] original = wrapped.getContentAsByteArray();
            byte[] responseAes = sharedAes != null ? sharedAes : sessionAes;
            boolean canEncrypt = responseAes != null || cryptoService.hasKeys();
            if (original.length > 0 && canEncrypt) {
                String payload;
                if (responseAes != null) {
                    String encrypted = cryptoService.encryptAesBase64(responseAes, original);
                    payload = objectMapper.writeValueAsString(Map.of(
                            "encrypted", true,
                            "data", encrypted,
                            "traceId", com.somirk.platform.shared.api.TraceId.current(),
                            "timestamp", Instant.now().toString()));
                } else {
                    Map<String, String> enc = cryptoService.encryptPayload(
                            new String(original, StandardCharsets.UTF_8));
                    payload = objectMapper.writeValueAsString(Map.of(
                            "encrypted", true,
                            "key", enc.get("key"),
                            "data", enc.get("data"),
                            "traceId", com.somirk.platform.shared.api.TraceId.current(),
                            "timestamp", Instant.now().toString()));
                }
                byte[] out = payload.getBytes(StandardCharsets.UTF_8);
                response.resetBuffer();
                response.setStatus(wrapped.getStatus());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.setContentLength(out.length);
                response.getOutputStream().write(out);
                return;
            }
        }
        wrapped.copyBodyToResponse();
    }

    private byte[] unwrapSessionKey(HttpServletRequest request) {
        String header = request.getHeader(SESSION_KEY_HEADER);
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            return cryptoService.unwrapSessionAesKey(header);
        } catch (RuntimeException e) {
            log.warn("X-Crypto-Key 解密失败，将使用 RSA 响应加密: {}", e.getMessage());
            return null;
        }
    }

    private static boolean isEncryptableResponse(ContentCachingResponseWrapper wrapped) {
        String contentType = wrapped.getContentType();
        return contentType == null || contentType.contains("application/json");
    }

    private static boolean isJson(HttpServletRequest request) {
        String ct = request.getContentType();
        return ct != null && ct.contains("application/json");
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                }

                @Override
                public int read() {
                    return inputStream.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
