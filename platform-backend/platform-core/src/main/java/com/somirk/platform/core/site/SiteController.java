package com.somirk.platform.core.site;

import com.somirk.platform.core.security.crypto.ApiCryptoService;
import com.somirk.platform.core.site.model.SiteBrandingView;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/site")
public class SiteController {
    private final SiteBrandingService siteBrandingService;
    private final ApiCryptoService apiCryptoService;

    public SiteController(SiteBrandingService siteBrandingService, ApiCryptoService apiCryptoService) {
        this.siteBrandingService = siteBrandingService;
        this.apiCryptoService = apiCryptoService;
    }

    @GetMapping("/branding")
    ApiResponse<SiteBrandingView> branding() {
        return ApiResponse.ok(siteBrandingService.branding(), TraceId.current());
    }

    @GetMapping("/crypto-public-key")
    ApiResponse<Map<String, Object>> cryptoPublicKey() {
        return ApiResponse.ok(Map.of(
                "enabled", apiCryptoService.encryptEnabled(),
                "scope", apiCryptoService.globalScope() ? "global" : "partial",
                "publicKey", apiCryptoService.publicKeyBase64() == null ? "" : apiCryptoService.publicKeyBase64()
        ), TraceId.current());
    }
}
