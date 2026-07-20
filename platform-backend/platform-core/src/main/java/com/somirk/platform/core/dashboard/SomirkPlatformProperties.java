package com.somirk.platform.core.dashboard;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "somirk.platform")
public class SomirkPlatformProperties {
    private String version = "0.2.1";
    private String frontendVersion = "0.2.1";
    private String repositoryUrl = "https://gitee.com/lancemorii-git/somirk-admin.git";
    private String contactWechat = "15035267995";
    private String contactEmail = "15035267995@163.com";
    private String databaseLabel = "MySQL 8.0";
    private String cacheLabel = "Redis";

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getFrontendVersion() {
        return frontendVersion;
    }

    public void setFrontendVersion(String frontendVersion) {
        this.frontendVersion = frontendVersion;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }

    public String getContactWechat() {
        return contactWechat;
    }

    public void setContactWechat(String contactWechat) {
        this.contactWechat = contactWechat;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getDatabaseLabel() {
        return databaseLabel;
    }

    public void setDatabaseLabel(String databaseLabel) {
        this.databaseLabel = databaseLabel;
    }

    public String getCacheLabel() {
        return cacheLabel;
    }

    public void setCacheLabel(String cacheLabel) {
        this.cacheLabel = cacheLabel;
    }
}
