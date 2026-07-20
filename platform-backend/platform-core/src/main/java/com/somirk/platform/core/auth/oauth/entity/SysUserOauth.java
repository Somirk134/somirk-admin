package com.somirk.platform.core.auth.oauth.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;
import com.somirk.platform.core.identity.support.UuidTypeHandler;

import java.time.Instant;
import java.util.UUID;

@Table("sys_user_oauth")
public class SysUserOauth {
    @Id
    @Column(typeHandler = UuidTypeHandler.class)
    private UUID id;
    @Column(typeHandler = UuidTypeHandler.class)
    private UUID userId;
    private String provider;
    private String openId;
    private String unionId;
    private Instant createdAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getOpenId() {
        return openId;
    }

    public void setOpenId(String openId) {
        this.openId = openId;
    }

    public String getUnionId() {
        return unionId;
    }

    public void setUnionId(String unionId) {
        this.unionId = unionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
