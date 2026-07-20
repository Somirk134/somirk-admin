package com.somirk.platform.core.dashboard;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.somirk.platform.core.configgroup.runtime.ConfigJsonReader;
import com.somirk.platform.core.dashboard.model.DashboardChangelogView;
import com.somirk.platform.core.dashboard.model.DashboardOverviewView;
import com.somirk.platform.core.dashboard.model.DashboardStatsView;
import com.somirk.platform.core.dashboard.model.DashboardSystemInfoView;
import com.somirk.platform.core.site.SiteBrandingService;
import org.springframework.boot.SpringBootVersion;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardService {
    private static final String FRONTEND_FRAMEWORK = "Vue 3 + Naive UI";
    private static final String BACKEND_FRAMEWORK = "Spring Boot 4";

    private final JdbcTemplate jdbcTemplate;
    private final SiteBrandingService siteBrandingService;
    private final ConfigJsonReader configReader;
    private final SomirkPlatformProperties platformProperties;
    private final ObjectMapper objectMapper;

    public DashboardService(
            JdbcTemplate jdbcTemplate,
            SiteBrandingService siteBrandingService,
            ConfigJsonReader configJsonReader,
            SomirkPlatformProperties platformProperties,
            ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.siteBrandingService = siteBrandingService;
        this.configReader = configJsonReader;
        this.platformProperties = platformProperties;
        this.objectMapper = objectMapper;
    }

    public DashboardStatsView stats() {
        var userCount = count("SELECT COUNT(*) FROM sys_user");
        var roleCount = count("SELECT COUNT(*) FROM sys_role");
        var menuCount = count("SELECT COUNT(*) FROM sys_navigation WHERE type = 'ROUTE' AND visible = 1");
        var permissionCount = count("SELECT COUNT(*) FROM sys_permission");
        return new DashboardStatsView(userCount, roleCount, menuCount, permissionCount);
    }

    public DashboardOverviewView overview() {
        var branding = siteBrandingService.branding();
        var repositoryUrl = configReader.text("system", "repositoryUrl", platformProperties.getRepositoryUrl());
        var contactWechat = configReader.text("system", "contactWechat", platformProperties.getContactWechat());
        var contactEmail = configReader.text("system", "contactEmail", platformProperties.getContactEmail());
        var system = new DashboardSystemInfoView(
                branding.siteName(),
                branding.siteDescription(),
                platformProperties.getFrontendVersion(),
                platformProperties.getVersion(),
                FRONTEND_FRAMEWORK,
                BACKEND_FRAMEWORK,
                System.getProperty("java.version", "-"),
                SpringBootVersion.getVersion(),
                repositoryUrl,
                contactWechat,
                contactEmail,
                branding.copyright(),
                configReader.text("system", "authorName", "Somirk"),
                configReader.text("system", "authorBio",
                        "开源作者全栈开发，专注于后台管理系统的开发与优化。"),
                configReader.text("system", "authorAvatarUrl", "/author-avatar.png"),
                platformProperties.getDatabaseLabel(),
                platformProperties.getCacheLabel());
        return new DashboardOverviewView(stats(), system, changelog());
    }

    private List<DashboardChangelogView> changelog() {
        try (var input = new ClassPathResource("dashboard/changelog.json").getInputStream()) {
            return objectMapper.readValue(input, new TypeReference<List<DashboardChangelogView>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private int count(String sql) {
        var value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }
}
