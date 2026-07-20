package com.somirk.platform.core.site.model;

public record SiteBrandingView(
        String siteName,
        String siteDescription,
        String siteLogo,
        String copyright,
        String icp,
        boolean watermarkEnabled,
        String watermarkType,
        String watermarkCustomText,
        double watermarkOpacity,
        boolean disableDevtool) {
}
