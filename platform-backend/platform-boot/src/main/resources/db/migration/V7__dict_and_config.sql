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

INSERT INTO sys_dict_type (id, code, name, remark) VALUES
('0190f6c4-6200-7000-8000-000000000601', 'sys_user_status', '用户状态', '系统用户启用/禁用'),
('0190f6c4-6200-7000-8000-000000000602', 'sys_normal_disable', '通用状态', '正常/停用');

INSERT INTO sys_dict_data (id, type_code, label, value, sort) VALUES
('0190f6c4-6200-7000-8000-000000000611', 'sys_user_status', '正常', 'ACTIVE', 1),
('0190f6c4-6200-7000-8000-000000000612', 'sys_user_status', '停用', 'DISABLED', 2),
('0190f6c4-6200-7000-8000-000000000613', 'sys_normal_disable', '正常', 'ACTIVE', 1),
('0190f6c4-6200-7000-8000-000000000614', 'sys_normal_disable', '停用', 'DISABLED', 2);

INSERT INTO sys_config (id, config_key, config_value, name, remark) VALUES
('0190f6c4-6200-7000-8000-000000000621', 'sys.site.name', 'Somirk Admin', '站点名称', '登录页与浏览器标题'),
('0190f6c4-6200-7000-8000-000000000622', 'sys.user.initPassword', 'Somirk@2026', '初始密码', '新建用户默认密码');

INSERT INTO sys_permission (id, code, name, source, type) VALUES
('0190f6c4-6200-7000-8000-000000000341', 'system:dict:list', '字典列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000342', 'system:dict:add', '新增字典', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000343', 'system:dict:edit', '编辑字典', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000344', 'system:dict:delete', '删除字典', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000351', 'system:config:list', '参数列表', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000352', 'system:config:add', '新增参数', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000353', 'system:config:edit', '编辑参数', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000354', 'system:config:delete', '删除参数', 'platform', 'ACTION')
ON CONFLICT (code) DO NOTHING;

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id FROM sys_permission
WHERE code LIKE 'system:dict:%' OR code LIKE 'system:config:%'
ON CONFLICT DO NOTHING;

INSERT INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible, tenant_id) VALUES
('system-dict', 'system', '字典管理', '/system/dict', 'catalog', 'system:dict:list', 'ROUTE', 150, TRUE, NULL),
('system-config', 'system', '参数配置', '/system/config', 'settings-adjust', 'system:config:list', 'ROUTE', 160, TRUE, NULL)
ON CONFLICT (id) DO NOTHING;
