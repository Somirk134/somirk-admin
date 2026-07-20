package com.somirk.platform.core.dashboard.model;

public record DashboardSystemInfoView(
        String siteName,
        String siteDescription,
        String frontendVersion,
        String backendVersion,
        String frontendFramework,
        String backendFramework,
        String javaVersion,
        String springBootVersion,
        String repositoryUrl,
        String contactWechat,
        String contactEmail,
        String copyright,
        String authorName,
        String authorBio,
        String authorAvatarUrl,
        String databaseLabel,
        String cacheLabel) {
}
