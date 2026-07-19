CREATE TABLE sys_oper_log (
    id UUID PRIMARY KEY,
    user_id UUID,
    username VARCHAR(64),
    tenant_id UUID,
    module VARCHAR(64) NOT NULL,
    action VARCHAR(128) NOT NULL,
    request_method VARCHAR(16) NOT NULL,
    request_uri VARCHAR(512) NOT NULL,
    ip VARCHAR(64),
    status VARCHAR(16) NOT NULL,
    error_msg VARCHAR(1024),
    duration_ms BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_login_log (
    id UUID PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    ip VARCHAR(64),
    status VARCHAR(16) NOT NULL,
    message VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_oper_log_created ON sys_oper_log(created_at DESC);
CREATE INDEX idx_oper_log_user ON sys_oper_log(user_id);
CREATE INDEX idx_login_log_created ON sys_login_log(created_at DESC);
CREATE INDEX idx_login_log_username ON sys_login_log(username);

INSERT INTO sys_permission (id, code, name, source, type) VALUES
('0190f6c4-6200-7000-8000-000000000361', 'system:operlog:list', '操作日志', 'platform', 'API'),
('0190f6c4-6200-7000-8000-000000000371', 'system:loginlog:list', '登录日志', 'platform', 'API')
ON CONFLICT (code) DO NOTHING;

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id FROM sys_permission
WHERE code IN ('system:operlog:list', 'system:loginlog:list')
ON CONFLICT DO NOTHING;

INSERT INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible, tenant_id) VALUES
('system-operlog', 'system', '操作日志', '/system/oper-log', 'document', 'system:operlog:list', 'ROUTE', 170, TRUE, NULL),
('system-loginlog', 'system', '登录日志', '/system/login-log', 'login', 'system:loginlog:list', 'ROUTE', 180, TRUE, NULL)
ON CONFLICT (id) DO NOTHING;
