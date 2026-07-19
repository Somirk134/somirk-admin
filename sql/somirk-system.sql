-- =============================================================================
-- Somirk Admin 完整初始化脚本（与 Flyway V1__somirk_init.sql 内容一致）
-- =============================================================================
-- 正常使用：无需手动执行本文件，启动 Spring Boot 后 Flyway 会自动迁移。
-- 手动执行场景：用 psql 初始化空库、或对照表结构。
--
-- 开发环境重建数据库：
--   docker compose -f deploy/compose.yml down -v
--   docker compose -f deploy/compose.yml up -d
--   然后启动后端，Flyway 自动执行 V1
-- =============================================================================

-- 以下内容与 platform-boot/src/main/resources/db/migration/V1__somirk_init.sql 保持同步
-- Somirk Admin 数据库初始化（Flyway V1，新环境仅需执行此脚本）
-- 开发环境重建：docker compose -f deploy/compose.yml down -v && docker compose -f deploy/compose.yml up -d

-- ---------------------------------------------------------------------------
-- 身份与租�?-- ---------------------------------------------------------------------------
CREATE TABLE sys_tenant (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_dept (
    id UUID PRIMARY KEY,
    parent_id UUID REFERENCES sys_dept(id) ON DELETE SET NULL,
    name VARCHAR(128) NOT NULL,
    sort INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_user (
    id UUID PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(128) NOT NULL,
    email VARCHAR(255),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    dept_id UUID REFERENCES sys_dept(id),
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
    type VARCHAR(32) NOT NULL DEFAULT 'ACTION',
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

-- ---------------------------------------------------------------------------
-- 导航、字典、参�?-- ---------------------------------------------------------------------------
CREATE TABLE sys_navigation (
    id VARCHAR(128) PRIMARY KEY,
    parent_id VARCHAR(128) REFERENCES sys_navigation(id) ON DELETE CASCADE,
    name VARCHAR(128) NOT NULL,
    path VARCHAR(512),
    icon VARCHAR(64),
    permission VARCHAR(128),
    type VARCHAR(32) NOT NULL DEFAULT 'ROUTE',
    sort INT NOT NULL DEFAULT 0,
    visible BOOLEAN NOT NULL DEFAULT TRUE,
    tenant_id UUID REFERENCES sys_tenant(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_dict_type (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    remark VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_dict_data (
    id UUID PRIMARY KEY,
    type_code VARCHAR(64) NOT NULL REFERENCES sys_dict_type(code) ON DELETE CASCADE,
    label VARCHAR(128) NOT NULL,
    value VARCHAR(128) NOT NULL,
    sort INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    remark VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (type_code, value)
);

CREATE TABLE sys_config (
    id UUID PRIMARY KEY,
    config_key VARCHAR(128) NOT NULL UNIQUE,
    config_value TEXT NOT NULL,
    name VARCHAR(128) NOT NULL,
    remark VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------------
-- 工作台与插件
-- ---------------------------------------------------------------------------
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

-- Spring Authorization Server JDBC 表（OAuth2 预留�?CREATE TABLE oauth2_registered_client (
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

-- ---------------------------------------------------------------------------
-- 索引
-- ---------------------------------------------------------------------------
CREATE INDEX idx_tenant_member_tenant ON sys_tenant_member(tenant_id);
CREATE INDEX idx_role_tenant ON sys_role(tenant_id);
CREATE INDEX idx_workbench_tenant_user ON sys_workbench_layout(tenant_id, user_id);
CREATE INDEX idx_navigation_tenant ON sys_navigation(tenant_id);
CREATE INDEX idx_navigation_parent ON sys_navigation(parent_id);
CREATE INDEX idx_navigation_sort ON sys_navigation(sort);
CREATE INDEX idx_platform_plugin_state ON platform_plugin(state);
CREATE INDEX idx_platform_plugin_version_plugin ON platform_plugin_version(plugin_id, installed_at DESC);

-- ---------------------------------------------------------------------------
-- 种子数据
-- ---------------------------------------------------------------------------
INSERT INTO sys_tenant (id, code, name) VALUES
('0190f6c4-6200-7000-8000-000000000001', 'demo', 'Somirk 演示企业');

INSERT INTO sys_dept (id, parent_id, name, sort) VALUES
('0190f6c4-6200-7000-8000-000000000501', NULL, 'Somirk 科技', 1),
('0190f6c4-6200-7000-8000-000000000502', '0190f6c4-6200-7000-8000-000000000501', '研发中心', 1);

-- 演示管理员：admin / Somirk@2026
INSERT INTO sys_user (id, username, password_hash, display_name, email, status, dept_id) VALUES
('0190f6c4-6200-7000-8000-000000000101', 'admin', '{bcrypt}$2b$10$2T0SmI.TXZd7QA44SU0XAOVM4msfhmgeVFWFFSLC88DZmec4jQXPG', '平台管理�?, 'admin@somirk.dev', 'ACTIVE', '0190f6c4-6200-7000-8000-000000000501');

INSERT INTO sys_tenant_member (id, tenant_id, user_id, status) VALUES
('0190f6c4-6200-7000-8000-000000000102', '0190f6c4-6200-7000-8000-000000000001', '0190f6c4-6200-7000-8000-000000000101', 'ACTIVE');

INSERT INTO sys_role (id, tenant_id, code, name, built_in) VALUES
('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000001', 'tenant-admin', '租户管理�?, TRUE);

INSERT INTO sys_permission (id, code, name, source, type) VALUES
('0190f6c4-6200-7000-8000-000000000201', 'workbench:read', '查看工作�?, 'platform', 'MENU'),
('0190f6c4-6200-7000-8000-000000000202', 'platform:plugin:manage', '管理插件', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000203', 'file:upload', '上传文件', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000204', 'platform:plugin:install', '安装插件', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000205', 'platform:data:export', '导出数据', 'platform', 'DATA'),
('0190f6c4-6200-7000-8000-000000000301', 'system:user:list', '用户列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000302', 'system:user:add', '新增用户', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000303', 'system:user:edit', '编辑用户', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000304', 'system:user:delete', '删除用户', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000311', 'system:role:list', '角色列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000312', 'system:role:add', '新增角色', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000313', 'system:role:edit', '编辑角色', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000314', 'system:role:delete', '删除角色', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000321', 'system:menu:list', '菜单列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000322', 'system:menu:add', '新增菜单', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000323', 'system:menu:edit', '编辑菜单', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000324', 'system:menu:delete', '删除菜单', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000331', 'system:dept:list', '部门列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000332', 'system:dept:add', '新增部门', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000333', 'system:dept:edit', '编辑部门', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000334', 'system:dept:delete', '删除部门', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000341', 'system:dict:list', '字典列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000342', 'system:dict:add', '新增字典', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000343', 'system:dict:edit', '编辑字典', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000344', 'system:dict:delete', '删除字典', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000351', 'system:config:list', '参数列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000352', 'system:config:add', '新增参数', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000353', 'system:config:edit', '编辑参数', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000354', 'system:config:delete', '删除参数', 'platform', 'ACTION');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id FROM sys_permission;

INSERT INTO sys_member_role (tenant_member_id, role_id) VALUES
('0190f6c4-6200-7000-8000-000000000102', '0190f6c4-6200-7000-8000-000000000401');

-- tenant_id �?NULL 表示平台级菜�?INSERT INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible, tenant_id) VALUES
('workbench', NULL, '工作�?, '/', 'dashboard', 'workbench:read', 'ROUTE', 10, TRUE, NULL),
('plugins', NULL, '插件中心', '/plugins', 'extension', 'platform:plugin:manage', 'ROUTE', 20, TRUE, NULL),
('system', NULL, '系统管理', NULL, 'settings', NULL, 'DIR', 100, TRUE, NULL),
('system-user', 'system', '用户管理', '/system/user', 'user', 'system:user:list', 'ROUTE', 110, TRUE, NULL),
('system-role', 'system', '角色管理', '/system/role', 'user-role', 'system:role:list', 'ROUTE', 120, TRUE, NULL),
('system-menu', 'system', '菜单管理', '/system/menu', 'menu', 'system:menu:list', 'ROUTE', 130, TRUE, NULL),
('system-dept', 'system', '部门管理', '/system/dept', 'tree-view', 'system:dept:list', 'ROUTE', 140, TRUE, NULL),
('system-dict', 'system', '字典管理', '/system/dict', 'catalog', 'system:dict:list', 'ROUTE', 150, TRUE, NULL),
('system-config', 'system', '参数配置', '/system/config', 'settings-adjust', 'system:config:list', 'ROUTE', 160, TRUE, NULL);

INSERT INTO sys_dict_type (id, code, name, remark) VALUES
('0190f6c4-6200-7000-8000-000000000601', 'sys_user_status', '用户状�?, '系统用户启用/禁用'),
('0190f6c4-6200-7000-8000-000000000602', 'sys_normal_disable', '通用状�?, '正常/停用');

INSERT INTO sys_dict_data (id, type_code, label, value, sort) VALUES
('0190f6c4-6200-7000-8000-000000000611', 'sys_user_status', '正常', 'ACTIVE', 1),
('0190f6c4-6200-7000-8000-000000000612', 'sys_user_status', '停用', 'DISABLED', 2),
('0190f6c4-6200-7000-8000-000000000613', 'sys_normal_disable', '正常', 'ACTIVE', 1),
('0190f6c4-6200-7000-8000-000000000614', 'sys_normal_disable', '停用', 'DISABLED', 2);

INSERT INTO sys_config (id, config_key, config_value, name, remark) VALUES
('0190f6c4-6200-7000-8000-000000000621', 'sys.site.name', 'Somirk Admin', '站点名称', '登录页与浏览器标�?),
('0190f6c4-6200-7000-8000-000000000622', 'sys.user.initPassword', 'Somirk@2026', '初始密码', '新建用户默认密码');
