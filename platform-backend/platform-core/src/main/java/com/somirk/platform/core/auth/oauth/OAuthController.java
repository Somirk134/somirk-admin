package com.somirk.platform.core.auth.oauth;

import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/oauth")
public class OAuthController {
    private final OAuthLoginService oauthLoginService;

    public OAuthController(OAuthLoginService oauthLoginService) {
        this.oauthLoginService = oauthLoginService;
    }

    @GetMapping("/providers")
    ApiResponse<List<Map<String, Object>>> providers() {
        return ApiResponse.ok(oauthLoginService.providers(), TraceId.current());
    }

    @GetMapping("/authorize/{provider}")
    ApiResponse<Map<String, String>> authorize(
            @PathVariable String provider,
            @RequestParam String redirectUri,
            HttpServletRequest request) {
        return ApiResponse.ok(oauthLoginService.authorize(provider, redirectUri, request), TraceId.current());
    }

    @GetMapping("/callback/{provider}")
    void callback(
            @PathVariable String provider,
            @RequestParam String code,
            @RequestParam String state,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        String redirect = oauthLoginService.callback(provider, code, state, request);
        response.sendRedirect(redirect);
    }
}
