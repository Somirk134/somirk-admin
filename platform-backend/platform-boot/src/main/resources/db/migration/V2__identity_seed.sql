-- 演示管理员账号，密码为 Somirk@2026（bcrypt）
INSERT INTO sys_user (id, username, password_hash, display_name, email, status) VALUES
('0190f6c4-6200-7000-8000-000000000101', 'admin', '{bcrypt}$2b$10$2T0SmI.TXZd7QA44SU0XAOVM4msfhmgeVFWFFSLC88DZmec4jQXPG', '平台管理员', 'admin@somirk.dev', 'ACTIVE');

INSERT INTO sys_tenant_member (id, tenant_id, user_id, status) VALUES
('0190f6c4-6200-7000-8000-000000000301', '0190f6c4-6200-7000-8000-000000000001', '0190f6c4-6200-7000-8000-000000000101', 'ACTIVE');

INSERT INTO sys_role (id, tenant_id, code, name, built_in) VALUES
('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000001', 'tenant-admin', '租户管理员', TRUE);

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id FROM sys_permission;

INSERT INTO sys_member_role (tenant_member_id, role_id) VALUES
('0190f6c4-6200-7000-8000-000000000301', '0190f6c4-6200-7000-8000-000000000401');
