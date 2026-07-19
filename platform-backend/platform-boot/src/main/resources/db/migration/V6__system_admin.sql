CREATE TABLE sys_dept (
    id UUID PRIMARY KEY,
    parent_id UUID REFERENCES sys_dept(id) ON DELETE SET NULL,
    name VARCHAR(128) NOT NULL,
    sort INT NOT NULL DEFAULT 0,
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS dept_id UUID REFERENCES sys_dept(id);

INSERT INTO sys_dept (id, parent_id, name, sort) VALUES
('0190f6c4-6200-7000-8000-000000000501', NULL, 'Somirk 科技', 1),
('0190f6c4-6200-7000-8000-000000000502', '0190f6c4-6200-7000-8000-000000000501', '研发中心', 1);

UPDATE sys_user SET dept_id = '0190f6c4-6200-7000-8000-000000000501'
WHERE id = '0190f6c4-6200-7000-8000-000000000101';

INSERT INTO sys_permission (id, code, name, source, type) VALUES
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
('0190f6c4-6200-7000-8000-000000000334', 'system:dept:delete', '删除部门', 'platform', 'ACTION')
ON CONFLICT (code) DO NOTHING;

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id FROM sys_permission
WHERE code LIKE 'system:%'
ON CONFLICT DO NOTHING;

INSERT INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible, tenant_id) VALUES
('system', NULL, '系统管理', NULL, 'settings', NULL, 'DIR', 100, TRUE, NULL),
('system-user', 'system', '用户管理', '/system/user', 'user', 'system:user:list', 'ROUTE', 110, TRUE, NULL),
('system-role', 'system', '角色管理', '/system/role', 'user-role', 'system:role:list', 'ROUTE', 120, TRUE, NULL),
('system-menu', 'system', '菜单管理', '/system/menu', 'menu', 'system:menu:list', 'ROUTE', 130, TRUE, NULL),
('system-dept', 'system', '部门管理', '/system/dept', 'tree-view', 'system:dept:list', 'ROUTE', 140, TRUE, NULL)
ON CONFLICT (id) DO NOTHING;
