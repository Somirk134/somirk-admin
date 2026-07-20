package com.somirk.platform.core.auth;

import com.somirk.platform.core.auth.model.RegisterRequest;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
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

    @PostMapping("/register")
    ApiResponse<String> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request), TraceId.current());
    }
}
