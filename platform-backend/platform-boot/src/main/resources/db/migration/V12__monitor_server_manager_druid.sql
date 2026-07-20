-- 服务器管理（SSH）+ SQL 监控菜单

CREATE TABLE IF NOT EXISTS sys_server
(
    id                 CHAR(36)     NOT NULL PRIMARY KEY,
    name               VARCHAR(128) NOT NULL,
    host               VARCHAR(255) NOT NULL,
    port               INT          NOT NULL DEFAULT 22,
    username           VARCHAR(128) NOT NULL,
    auth_type          INT          NOT NULL DEFAULT 1 COMMENT '1-密码 2-密钥',
    password           VARCHAR(512) NULL,
    private_key        TEXT         NULL,
    passphrase         VARCHAR(512) NULL,
    description        VARCHAR(512) NULL,
    status             INT          NOT NULL DEFAULT 1 COMMENT '0-禁用 1-启用',
    sort               INT          NOT NULL DEFAULT 0,
    last_connect_time  DATETIME(3)  NULL,
    created_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at         DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    INDEX idx_sys_server_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000441', 'monitor:server-manager:list', '服务器管理列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000442', 'monitor:server-manager:add', '新增服务器', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000443', 'monitor:server-manager:edit', '编辑服务器', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000444', 'monitor:server-manager:delete', '删除服务器', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000445', 'monitor:server-manager:test', '测试服务器连接', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000446', 'monitor:server-manager:connect', 'SSH终端连接', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000447', 'monitor:druid:list', 'SQL监控', 'API');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000441'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000442'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000443'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000444'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000445'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000446'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000447');

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES ('nav-server-manager', 'nav-monitor', '服务器管理', '/monitor/server-manager', 'ServerOutline', 'monitor:server-manager:list', 'ROUTE', 36, 1),
       ('nav-druid', 'nav-monitor', 'SQL监控', '/monitor/druid', 'PieChartOutline', 'monitor:druid:list', 'ROUTE', 37, 1);
