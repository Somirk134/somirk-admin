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

CREATE INDEX idx_navigation_tenant ON sys_navigation(tenant_id);
CREATE INDEX idx_navigation_parent ON sys_navigation(parent_id);
CREATE INDEX idx_navigation_sort ON sys_navigation(sort);

-- tenant_id 为 NULL 表示平台级菜单，对所有租户可见
INSERT INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible, tenant_id) VALUES
('workbench', NULL, '工作台', '/', 'dashboard', 'workbench:read', 'ROUTE', 10, TRUE, NULL),
('plugins', NULL, '插件中心', '/plugins', 'extension', 'platform:plugin:manage', 'ROUTE', 20, TRUE, NULL);
