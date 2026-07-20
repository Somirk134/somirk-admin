package com.somirk.platform.core.site;

import com.somirk.platform.core.site.model.SiteBrandingView;
import com.somirk.platform.shared.api.ApiResponse;
import com.somirk.platform.shared.api.TraceId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/site")
public class SiteController {
    private final SiteBrandingService siteBrandingService;

    public SiteController(SiteBrandingService siteBrandingService) {
        this.siteBrandingService = siteBrandingService;
    }

    @GetMapping("/branding")
    ApiResponse<SiteBrandingView> branding() {
        return ApiResponse.ok(siteBrandingService.branding(), TraceId.current());
    }
}
