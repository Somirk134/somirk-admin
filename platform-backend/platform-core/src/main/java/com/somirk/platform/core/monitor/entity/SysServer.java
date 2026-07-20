package com.somirk.platform.core.monitor.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("sys_server")
public class SysServer {
    @Id
    private UUID id;
    private String name;
    private String host;
    private int port;
    private String username;
    /** 1-密码 2-密钥 */
    private int authType;
    private String password;
    private String privateKey;
    private String passphrase;
    private String description;
    /** 0-禁用 1-启用 */
    private int status;
    private int sort;
    private Instant lastConnectTime;
    private Instant createdAt;
    private Instant updatedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public int getAuthType() { return authType; }
    public void setAuthType(int authType) { this.authType = authType; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getPrivateKey() { return privateKey; }
    public void setPrivateKey(String privateKey) { this.privateKey = privateKey; }
    public String getPassphrase() { return passphrase; }
    public void setPassphrase(String passphrase) { this.passphrase = passphrase; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public int getSort() { return sort; }
    public void setSort(int sort) { this.sort = sort; }
    public Instant getLastConnectTime() { return lastConnectTime; }
    public void setLastConnectTime(Instant lastConnectTime) { this.lastConnectTime = lastConnectTime; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
