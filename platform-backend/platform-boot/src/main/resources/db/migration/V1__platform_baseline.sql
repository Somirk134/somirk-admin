CREATE TABLE sys_tenant (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_user (
    id UUID PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    email VARCHAR(255),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_tenant_member (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES sys_tenant(id),
    user_id UUID NOT NULL REFERENCES sys_user(id),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (tenant_id, user_id)
);

CREATE TABLE sys_role (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES sys_tenant(id),
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    built_in BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (tenant_id, code)
);

CREATE TABLE sys_permission (
    id UUID PRIMARY KEY,
    code VARCHAR(128) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    source VARCHAR(64) NOT NULL DEFAULT 'platform',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_role_permission (
    role_id UUID NOT NULL REFERENCES sys_role(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES sys_permission(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE sys_member_role (
    tenant_member_id UUID NOT NULL REFERENCES sys_tenant_member(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES sys_role(id) ON DELETE CASCADE,
    PRIMARY KEY (tenant_member_id, role_id)
);

CREATE TABLE sys_workbench_layout (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES sys_tenant(id),
    user_id UUID NOT NULL REFERENCES sys_user(id),
    layout_json JSONB NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (tenant_id, user_id)
);

CREATE TABLE platform_plugin (
    id VARCHAR(128) PRIMARY KEY,
    current_version VARCHAR(64),
    state VARCHAR(24) NOT NULL,
    package_checksum VARCHAR(128),
    installed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE platform_plugin_version (
    plugin_id VARCHAR(128) NOT NULL REFERENCES platform_plugin(id),
    version VARCHAR(64) NOT NULL,
    manifest_json JSONB NOT NULL,
    package_path VARCHAR(512) NOT NULL,
    installed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (plugin_id, version)
);

CREATE TABLE platform_plugin_config (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES sys_tenant(id),
    plugin_id VARCHAR(128) NOT NULL REFERENCES platform_plugin(id),
    config_json JSONB NOT NULL DEFAULT '{}',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (tenant_id, plugin_id)
);

CREATE TABLE platform_plugin_migration (
    plugin_id VARCHAR(128) NOT NULL,
    version VARCHAR(64) NOT NULL,
    script VARCHAR(255) NOT NULL,
    checksum VARCHAR(128) NOT NULL,
    applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (plugin_id, version, script)
);

CREATE INDEX idx_tenant_member_tenant ON sys_tenant_member(tenant_id);
CREATE INDEX idx_role_tenant ON sys_role(tenant_id);
CREATE INDEX idx_workbench_tenant_user ON sys_workbench_layout(tenant_id, user_id);

INSERT INTO sys_tenant(id, code, name) VALUES
('0190f6c4-6200-7000-8000-000000000001', 'demo', 'Somirk 演示企业');

INSERT INTO sys_permission(id, code, name) VALUES
('0190f6c4-6200-7000-8000-000000000201', 'workbench:read', '查看工作台'),
('0190f6c4-6200-7000-8000-000000000202', 'platform:plugin:manage', '管理插件'),
('0190f6c4-6200-7000-8000-000000000203', 'system:user:read', '查看用户');

INSERT INTO sys_permission(id, code, name) VALUES
('0190f6c4-6200-7000-8000-000000000204', 'file:upload', '上传文件');

-- Spring Authorization Server 官方 JDBC 表结构保持独立，便于未来替换授权存储实现。
CREATE TABLE oauth2_registered_client (
    id VARCHAR(100) PRIMARY KEY,
    client_id VARCHAR(100) NOT NULL,
    client_id_issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    client_secret VARCHAR(200),
    client_secret_expires_at TIMESTAMP,
    client_name VARCHAR(200) NOT NULL,
    client_authentication_methods VARCHAR(1000) NOT NULL,
    authorization_grant_types VARCHAR(1000) NOT NULL,
    redirect_uris VARCHAR(1000),
    post_logout_redirect_uris VARCHAR(1000),
    scopes VARCHAR(1000) NOT NULL,
    client_settings VARCHAR(2000) NOT NULL,
    token_settings VARCHAR(2000) NOT NULL
);

CREATE TABLE oauth2_authorization_consent (
    registered_client_id VARCHAR(100) NOT NULL,
    principal_name VARCHAR(200) NOT NULL,
    authorities VARCHAR(1000) NOT NULL,
    PRIMARY KEY (registered_client_id, principal_name)
);

CREATE TABLE oauth2_authorization (
    id VARCHAR(100) PRIMARY KEY,
    registered_client_id VARCHAR(100) NOT NULL,
    principal_name VARCHAR(200) NOT NULL,
    authorization_grant_type VARCHAR(100) NOT NULL,
    authorized_scopes VARCHAR(1000),
    attributes TEXT,
    state VARCHAR(500),
    authorization_code_value TEXT,
    authorization_code_issued_at TIMESTAMP,
    authorization_code_expires_at TIMESTAMP,
    authorization_code_metadata TEXT,
    access_token_value TEXT,
    access_token_issued_at TIMESTAMP,
    access_token_expires_at TIMESTAMP,
    access_token_metadata TEXT,
    access_token_type VARCHAR(100),
    access_token_scopes VARCHAR(1000),
    oidc_id_token_value TEXT,
    oidc_id_token_issued_at TIMESTAMP,
    oidc_id_token_expires_at TIMESTAMP,
    oidc_id_token_metadata TEXT,
    refresh_token_value TEXT,
    refresh_token_issued_at TIMESTAMP,
    refresh_token_expires_at TIMESTAMP,
    refresh_token_metadata TEXT,
    user_code_value TEXT,
    user_code_issued_at TIMESTAMP,
    user_code_expires_at TIMESTAMP,
    user_code_metadata TEXT,
    device_code_value TEXT,
    device_code_issued_at TIMESTAMP,
    device_code_expires_at TIMESTAMP,
    device_code_metadata TEXT
);
