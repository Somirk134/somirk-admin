package com.somirk.platform.core.site;

import com.somirk.platform.core.security.crypto.ApiCryptoService;
import com.somirk.platform.core.site.model.SiteBrandingView;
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
    SiteBrandingView branding() {
        return siteBrandingService.branding();
    }

    @GetMapping("/crypto-public-key")
    Map<String, Object> cryptoPublicKey() {
        return Map.of(
                "enabled", apiCryptoService.encryptEnabled(),
                "scope", apiCryptoService.globalScope() ? "global" : "partial",
                "publicKey", apiCryptoService.publicKeyBase64() == null ? "" : apiCryptoService.publicKeyBase64()
        );
    }
}
