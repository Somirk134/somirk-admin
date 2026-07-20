CREATE TABLE IF NOT EXISTS sys_dept
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    parent_id  CHAR(36) NULL,
    name       VARCHAR(128) NOT NULL,
    sort       INT          NOT NULL DEFAULT 0,
    status     VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_dept_parent FOREIGN KEY (parent_id) REFERENCES sys_dept (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_user
(
    id            CHAR(36)     NOT NULL PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(128) NOT NULL,
    email         VARCHAR(255) NULL,
    phone         VARCHAR(32) NULL,
    avatar        VARCHAR(512) NULL,
    status        VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    dept_id       CHAR(36) NULL,
    created_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_user_username (username),
    CONSTRAINT fk_user_dept FOREIGN KEY (dept_id) REFERENCES sys_dept (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_role
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    code       VARCHAR(64)  NOT NULL,
    name       VARCHAR(128) NOT NULL,
    built_in   TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_role_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_permission
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    code       VARCHAR(128) NOT NULL,
    name       VARCHAR(128) NOT NULL,
    type       VARCHAR(32)  NOT NULL DEFAULT 'ACTION',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_permission_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_role_permission
(
    role_id       CHAR(36) NOT NULL,
    permission_id CHAR(36) NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_user_role
(
    user_id CHAR(36) NOT NULL,
    role_id CHAR(36) NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_navigation
(
    id         VARCHAR(128) NOT NULL PRIMARY KEY,
    parent_id  VARCHAR(128) NULL,
    name       VARCHAR(128) NOT NULL,
    path       VARCHAR(512) NULL,
    icon       VARCHAR(64) NULL,
    permission VARCHAR(128) NULL,
    type       VARCHAR(32)  NOT NULL DEFAULT 'ROUTE',
    sort       INT          NOT NULL DEFAULT 0,
    visible    TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_nav_parent FOREIGN KEY (parent_id) REFERENCES sys_navigation (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_dict_type
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    code       VARCHAR(64)  NOT NULL,
    name       VARCHAR(128) NOT NULL,
    status     VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    remark     VARCHAR(512) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_dict_type_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_dict_data
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    type_code  VARCHAR(64)  NOT NULL,
    label      VARCHAR(128) NOT NULL,
    value      VARCHAR(128) NOT NULL,
    sort       INT          NOT NULL DEFAULT 0,
    status     VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    remark     VARCHAR(512) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_dict_data_type_value (type_code, value),
    CONSTRAINT fk_dict_data_type FOREIGN KEY (type_code) REFERENCES sys_dict_type (code) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_config
(
    id           CHAR(36)     NOT NULL PRIMARY KEY,
    config_key   VARCHAR(128) NOT NULL,
    config_value TEXT         NOT NULL,
    name         VARCHAR(128) NOT NULL,
    remark       VARCHAR(512) NULL,
    created_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_oper_log
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    user_id        CHAR(36) NULL,
    username       VARCHAR(64) NULL,
    module         VARCHAR(64)  NOT NULL,
    action         VARCHAR(128) NOT NULL,
    request_method VARCHAR(16)  NOT NULL,
    request_uri    VARCHAR(512) NOT NULL,
    ip             VARCHAR(64) NULL,
    status         VARCHAR(16)  NOT NULL,
    error_msg      VARCHAR(1024) NULL,
    duration_ms    BIGINT       NOT NULL DEFAULT 0,
    created_at     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_login_log
(
    id         CHAR(36)    NOT NULL PRIMARY KEY,
    username   VARCHAR(64) NOT NULL,
    ip         VARCHAR(64) NULL,
    status     VARCHAR(16) NOT NULL,
    message    VARCHAR(512) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 索引幂等创建（表已存在时 CREATE INDEX 会因重名失败）
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user_role' AND INDEX_NAME = 'idx_user_role_user') = 0,
    'CREATE INDEX idx_user_role_user ON sys_user_role (user_id)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_navigation' AND INDEX_NAME = 'idx_navigation_parent') = 0,
    'CREATE INDEX idx_navigation_parent ON sys_navigation (parent_id)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_navigation' AND INDEX_NAME = 'idx_navigation_sort') = 0,
    'CREATE INDEX idx_navigation_sort ON sys_navigation (sort)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_oper_log' AND INDEX_NAME = 'idx_oper_log_created') = 0,
    'CREATE INDEX idx_oper_log_created ON sys_oper_log (created_at DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_login_log' AND INDEX_NAME = 'idx_login_log_created') = 0,
    'CREATE INDEX idx_login_log_created ON sys_login_log (created_at DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

INSERT IGNORE INTO sys_dept (id, parent_id, name, sort)
VALUES ('0190f6c4-6200-7000-8000-000000000501', NULL, 'Somirk 科技', 1),
       ('0190f6c4-6200-7000-8000-000000000502', '0190f6c4-6200-7000-8000-000000000501', '研发中心', 1);

INSERT IGNORE INTO sys_user (id, username, password_hash, display_name, email, status, dept_id)
VALUES ('0190f6c4-6200-7000-8000-000000000101', 'admin',
        '{bcrypt}$2b$10$2T0SmI.TXZd7QA44SU0XAOVM4msfhmgeVFWFFSLC88DZmec4jQXPG', '管理员', 'admin@somirk.dev', 'ACTIVE',
        '0190f6c4-6200-7000-8000-000000000501');

INSERT IGNORE INTO sys_role (id, code, name, built_in)
VALUES ('0190f6c4-6200-7000-8000-000000000401', 'admin', '超级管理员', 1);

INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000201', 'dashboard:view', '控制台', 'MENU'),
       ('0190f6c4-6200-7000-8000-000000000301', 'system:user:list', '用户列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000302', 'system:user:add', '新增用户', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000303', 'system:user:edit', '编辑用户', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000304', 'system:user:delete', '删除用户', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000311', 'system:role:list', '角色列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000312', 'system:role:add', '新增角色', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000313', 'system:role:edit', '编辑角色', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000314', 'system:role:delete', '删除角色', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000321', 'system:menu:list', '菜单列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000322', 'system:menu:add', '新增菜单', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000323', 'system:menu:edit', '编辑菜单', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000324', 'system:menu:delete', '删除菜单', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000331', 'system:dept:list', '部门列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000332', 'system:dept:add', '新增部门', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000333', 'system:dept:edit', '编辑部门', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000334', 'system:dept:delete', '删除部门', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000341', 'system:dict:list', '字典列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000342', 'system:dict:add', '新增字典', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000343', 'system:dict:edit', '编辑字典', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000344', 'system:dict:delete', '删除字典', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000351', 'system:config:list', '参数列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000352', 'system:config:add', '新增参数', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000353', 'system:config:edit', '编辑参数', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000354', 'system:config:delete', '删除参数', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000361', 'system:operlog:list', '操作日志', 'API'),
       ('0190f6c4-6200-7000-8000-000000000371', 'system:loginlog:list', '登录日志', 'API');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id
FROM sys_permission;

INSERT IGNORE INTO sys_user_role (user_id, role_id)
VALUES ('0190f6c4-6200-7000-8000-000000000101', '0190f6c4-6200-7000-8000-000000000401');

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES ('dashboard', NULL, '控制台', '/', 'dashboard', 'dashboard:view', 'ROUTE', 10, 1),
       ('system', NULL, '系统管理', NULL, 'settings', NULL, 'DIR', 100, 1),
       ('system-user', 'system', '用户管理', '/system/user', 'user', 'system:user:list', 'ROUTE', 110, 1),
       ('system-role', 'system', '角色管理', '/system/role', 'user-role', 'system:role:list', 'ROUTE', 120, 1),
       ('system-menu', 'system', '菜单管理', '/system/menu', 'menu', 'system:menu:list', 'ROUTE', 130, 1),
       ('system-dept', 'system', '部门管理', '/system/dept', 'tree-view', 'system:dept:list', 'ROUTE', 140, 1),
       ('system-dict', 'system', '字典管理', '/system/dict', 'catalog', 'system:dict:list', 'ROUTE', 150, 1),
       ('system-config', 'system', '参数配置', '/system/config', 'settings-adjust', 'system:config:list', 'ROUTE', 160,
        1),
       ('system-operlog', 'system', '操作日志', '/system/oper-log', 'document', 'system:operlog:list', 'ROUTE', 170, 1),
       ('system-loginlog', 'system', '登录日志', '/system/login-log', 'login', 'system:loginlog:list', 'ROUTE', 180, 1);

INSERT IGNORE INTO sys_dict_type (id, code, name, remark)
VALUES ('0190f6c4-6200-7000-8000-000000000601', 'sys_user_status', '用户状态', '启用/停用'),
       ('0190f6c4-6200-7000-8000-000000000602', 'sys_normal_disable', '通用状态', '正常/停用');

INSERT IGNORE INTO sys_dict_data (id, type_code, label, value, sort)
VALUES ('0190f6c4-6200-7000-8000-000000000611', 'sys_user_status', '正常', 'ACTIVE', 1),
       ('0190f6c4-6200-7000-8000-000000000612', 'sys_user_status', '停用', 'DISABLED', 2),
       ('0190f6c4-6200-7000-8000-000000000613', 'sys_normal_disable', '正常', 'ACTIVE', 1),
       ('0190f6c4-6200-7000-8000-000000000614', 'sys_normal_disable', '停用', 'DISABLED', 2);

INSERT IGNORE INTO sys_config (id, config_key, config_value, name, remark)
VALUES ('0190f6c4-6200-7000-8000-000000000621', 'sys.site.name', 'Somirk Admin', '站点名称', '登录页标题'),
       ('0190f6c4-6200-7000-8000-000000000622', 'sys.user.initPassword', 'Somirk@2026', '初始密码', '新建用户默认密码');
