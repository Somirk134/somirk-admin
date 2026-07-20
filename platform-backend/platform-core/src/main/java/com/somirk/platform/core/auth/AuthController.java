package com.somirk.platform.core.auth;

import com.somirk.platform.core.auth.captcha.CaptchaService;
import com.somirk.platform.core.auth.captcha.CaptchaView;
import com.somirk.platform.core.auth.captcha.SliderCaptchaCheckRequest;
import com.somirk.platform.core.auth.captcha.SmsCaptchaRequest;
import com.somirk.platform.core.auth.model.RegisterRequest;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final CaptchaService captchaService;

    public AuthController(AuthService authService, CaptchaService captchaService) {
        this.authService = authService;
        this.captchaService = captchaService;
    }

    @GetMapping("/register/config")
    ApiResponse<Map<String, Object>> registerConfig() {
        var config = authService.registerConfig();
        return ApiResponse.ok(Map.of(
                "enabled", config.enabled(),
                "needAudit", config.needAudit(),
                "defaultRole", config.defaultRole()
        ), TraceId.current());
    }

    @GetMapping("/captcha")
    ApiResponse<CaptchaView> captcha(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String phone) {
        return ApiResponse.ok(captchaService.createByType(type, phone), TraceId.current());
    }

    @PostMapping("/captcha/sms")
    ApiResponse<CaptchaView> smsCaptcha(@Valid @RequestBody SmsCaptchaRequest request) {
        return ApiResponse.ok(captchaService.createSms(request.phone()), TraceId.current());
    }

    @PostMapping("/captcha/slider/check")
    ApiResponse<String> checkSliderCaptcha(@Valid @RequestBody SliderCaptchaCheckRequest request) {
        captchaService.checkSliderOrThrow(request.captchaId(), request.x());
        return ApiResponse.ok("ok", TraceId.current());
    }

    @GetMapping("/login/config")
    ApiResponse<Map<String, Object>> loginConfig() {
        var config = authService.loginConfig();
        return ApiResponse.ok(Map.of(
                "captchaEnabled", config.captchaEnabled(),
                "captchaType", config.captchaType(),
                "maxRetryCount", config.maxRetryCount(),
                "lockTime", config.lockTime(),
                "rememberMe", config.rememberMe()
        ), TraceId.current());
    }

    @PostMapping("/register")
    ApiResponse<String> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request), TraceId.current());
    }
}
