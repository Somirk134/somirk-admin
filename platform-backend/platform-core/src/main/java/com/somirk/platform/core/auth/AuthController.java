package com.somirk.platform.core.auth;

import com.somirk.platform.core.auth.captcha.CaptchaService;
import com.somirk.platform.core.auth.captcha.CaptchaView;
import com.somirk.platform.core.auth.captcha.SliderCaptchaCheckRequest;
import com.somirk.platform.core.auth.captcha.SmsCaptchaRequest;
import com.somirk.platform.core.auth.model.RegisterRequest;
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
    Map<String, Object> registerConfig() {
        var config = authService.registerConfig();
        return Map.of(
                "enabled", config.enabled(),
                "needAudit", config.needAudit(),
                "defaultRole", config.defaultRole()
        );
    }

    @GetMapping("/captcha")
    CaptchaView captcha(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String phone) {
        return captchaService.createByType(type, phone);
    }

    @PostMapping("/captcha/sms")
    CaptchaView smsCaptcha(@Valid @RequestBody SmsCaptchaRequest request) {
        return captchaService.createSms(request.phone());
    }

    @PostMapping("/captcha/slider/check")
    String checkSliderCaptcha(@Valid @RequestBody SliderCaptchaCheckRequest request) {
        captchaService.checkSliderOrThrow(request.captchaId(), request.x());
        return "ok";
    }

    @GetMapping("/login/config")
    Map<String, Object> loginConfig() {
        var config = authService.loginConfig();
        return Map.of(
                "captchaEnabled", config.captchaEnabled(),
                "captchaType", config.captchaType(),
                "maxRetryCount", config.maxRetryCount(),
                "lockTime", config.lockTime(),
                "rememberMe", config.rememberMe()
        );
    }

    @PostMapping("/register")
    String register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }
}
