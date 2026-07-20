-- Monitor 操作/登录日志扩展字段（与前端 OperLogItem / LoginLogItem 对齐，幂等）
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_oper_log' AND COLUMN_NAME = 'business_type') = 0,
    'ALTER TABLE sys_oper_log ADD COLUMN business_type INT NOT NULL DEFAULT 0 AFTER module',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_oper_log' AND COLUMN_NAME = 'java_method') = 0,
    'ALTER TABLE sys_oper_log ADD COLUMN java_method VARCHAR(512) NULL AFTER request_uri',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_oper_log' AND COLUMN_NAME = 'oper_param') = 0,
    'ALTER TABLE sys_oper_log ADD COLUMN oper_param TEXT NULL',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_oper_log' AND COLUMN_NAME = 'json_result') = 0,
    'ALTER TABLE sys_oper_log ADD COLUMN json_result TEXT NULL',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_login_log' AND COLUMN_NAME = 'login_location') = 0,
    'ALTER TABLE sys_login_log ADD COLUMN login_location VARCHAR(128) NULL',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_login_log' AND COLUMN_NAME = 'browser') = 0,
    'ALTER TABLE sys_login_log ADD COLUMN browser VARCHAR(64) NULL',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_login_log' AND COLUMN_NAME = 'os') = 0,
    'ALTER TABLE sys_login_log ADD COLUMN os VARCHAR(64) NULL',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 权限：日志删除 + 在线用户
INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000362', 'system:operlog:delete', '删除操作日志', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000372', 'system:loginlog:delete', '删除登录日志', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000387', 'monitor:online:list', '在线用户列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000388', 'monitor:online:kick', '强制下线', 'ACTION');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000362'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000372'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000387'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000388');

-- 示例操作日志（监控中心 OperLogItem 契约）
INSERT IGNORE INTO sys_oper_log (id, user_id, username, module, business_type, action, request_method, request_uri,
                          java_method, ip, status, error_msg, duration_ms, oper_param, json_result, created_at)
VALUES ('0190f6c4-6200-7000-8000-000000000701', '0190f6c4-6200-7000-8000-000000000101', 'admin', '用户管理', 4,
        'GET list', 'GET', '/api/v1/system/users',
        'com.somirk.modules.user.UserController.list()', '127.0.0.1', 'SUCCESS', NULL, 12,
        '{"page":1,"pageSize":10}', '{"code":0,"data":{"total":2}}', '2026-07-20 09:00:00.000'),
       ('0190f6c4-6200-7000-8000-000000000702', '0190f6c4-6200-7000-8000-000000000101', 'admin', '角色管理', 4,
        'GET list', 'GET', '/api/v1/system/roles',
        'com.somirk.modules.role.RoleController.list()', '127.0.0.1', 'SUCCESS', NULL, 18, '{}',
        '{"code":0,"data":[]}', '2026-07-20 09:02:11.000'),
       ('0190f6c4-6200-7000-8000-000000000703', '0190f6c4-6200-7000-8000-000000000101', 'admin', '用户管理', 2,
        'PUT update', 'PUT', '/api/v1/system/users/u-2',
        'com.somirk.modules.user.UserController.update()', '112.117.59.92', 'SUCCESS', NULL, 45,
        '{"displayName":"演示用户"}', '{"code":0}', '2026-07-20 09:05:33.000'),
       ('0190f6c4-6200-7000-8000-000000000704', '0190f6c4-6200-7000-8000-000000000101', 'admin', '文件管理', 5,
        'POST upload', 'POST', '/api/v1/files/upload',
        'com.somirk.modules.file.FileController.upload()', '112.117.59.92', 'SUCCESS', NULL, 866,
        '{"fileName":"logo.png"}', '{"code":0,"data":{"url":"https://picsum.photos/200"}}',
        '2026-07-20 09:08:02.000'),
       ('0190f6c4-6200-7000-8000-000000000705', NULL, 'demo', '系统配置', 2, 'PUT save', 'PUT',
        '/api/v1/config-groups/system', 'com.somirk.modules.config.ConfigController.save()', '192.168.1.8', 'FAIL',
        '权限不足', 6, '{"siteName":"Somirk Studio"}', '{"code":0}', '2026-07-20 09:10:44.000');

-- 示例登录日志（监控中心 LoginLogItem 契约）
INSERT IGNORE INTO sys_login_log (id, username, ip, status, message, login_location, browser, os, created_at)
VALUES ('0190f6c4-6200-7000-8000-000000000711', 'admin', '127.0.0.1', 'SUCCESS', '登录成功', '本地', 'Chrome 138',
        'Windows 11', '2026-07-20 09:00:00.000'),
       ('0190f6c4-6200-7000-8000-000000000712', 'demo', '192.168.1.8', 'SUCCESS', '登录成功', '云南昆明', 'Edge 138',
        'Windows 10', '2026-07-20 08:30:00.000'),
       ('0190f6c4-6200-7000-8000-000000000713', 'guest', '10.0.0.12', 'FAIL', '用户不存在', '内网', 'Firefox 141',
        'macOS 15', '2026-07-20 08:12:00.000'),
       ('0190f6c4-6200-7000-8000-000000000714', 'admin', '112.117.59.92', 'SUCCESS', '登录成功', '云南昆明',
        'Chrome 138', 'Windows 11', '2026-07-19 22:18:00.000');
