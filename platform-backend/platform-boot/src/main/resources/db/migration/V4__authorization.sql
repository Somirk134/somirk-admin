ALTER TABLE sys_permission
    ADD COLUMN type VARCHAR(32) NOT NULL DEFAULT 'ACTION';

UPDATE sys_permission SET type = 'MENU' WHERE code = 'workbench:read';
UPDATE sys_permission SET type = 'API' WHERE code IN ('platform:plugin:manage', 'file:upload', 'system:user:read');

-- 预留 ACTION / DATA 类型示例（当前未绑定角色，仅作模型占位）
INSERT INTO sys_permission (id, code, name, source, type) VALUES
('0190f6c4-6200-7000-8000-000000000205', 'platform:plugin:install', '安装插件', 'platform', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000206', 'platform:data:export', '导出数据', 'platform', 'DATA');

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id
FROM sys_permission
WHERE code = 'platform:plugin:install';
