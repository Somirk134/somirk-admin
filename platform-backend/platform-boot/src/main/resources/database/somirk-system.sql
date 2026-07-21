-- Somirk Admin 数据库初始化脚本
-- 适用：MySQL 8.0+ 空库执行（建议先 CREATE DATABASE somirk）
-- 默认管理员：admin / Somirk@2026

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------------
-- 表结构
-- ---------------------------------------------------------------------------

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
    gender        TINYINT      NOT NULL DEFAULT 0 COMMENT '0=未知, 1=男, 2=女',
    status        VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    is_quit       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否离职',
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
    built_in   TINYINT(1)   NOT NULL DEFAULT 0,
    data_scope VARCHAR(24)  NOT NULL DEFAULT 'ALL' COMMENT 'ALL=全部数据, SELF=仅本人',
    sort       INT          NOT NULL DEFAULT 0,
    status     VARCHAR(24)  NOT NULL DEFAULT 'ACTIVE',
    remark     VARCHAR(512) NULL,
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
    visible    TINYINT(1)   NOT NULL DEFAULT 1,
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
    business_type  INT          NOT NULL DEFAULT 0,
    action         VARCHAR(128) NOT NULL,
    request_method VARCHAR(16)  NOT NULL,
    request_uri    VARCHAR(512) NOT NULL,
    java_method    VARCHAR(512) NULL,
    oper_param     TEXT NULL,
    json_result    TEXT NULL,
    ip             VARCHAR(64) NULL,
    status         VARCHAR(16)  NOT NULL,
    error_msg      VARCHAR(1024) NULL,
    duration_ms    BIGINT       NOT NULL DEFAULT 0,
    created_at     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_oper_log_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_login_log
(
    id             CHAR(36)    NOT NULL PRIMARY KEY,
    username       VARCHAR(64) NOT NULL,
    ip             VARCHAR(64) NULL,
    login_location VARCHAR(128) NULL,
    browser        VARCHAR(64) NULL,
    os             VARCHAR(64) NULL,
    status         VARCHAR(16) NOT NULL,
    message        VARCHAR(512) NULL,
    created_at     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_login_log_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS gen_table
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    table_name     VARCHAR(128) NOT NULL,
    table_comment  VARCHAR(256) NOT NULL DEFAULT '',
    class_name     VARCHAR(128) NOT NULL,
    module_name    VARCHAR(64)  NOT NULL,
    business_name  VARCHAR(64)  NOT NULL,
    function_name  VARCHAR(128) NOT NULL,
    package_name   VARCHAR(256) NOT NULL,
    author         VARCHAR(64)  NOT NULL,
    preset         VARCHAR(24)  NOT NULL DEFAULT 'fullstack',
    form_layout    VARCHAR(24)  NOT NULL DEFAULT 'grid',
    gen_type       VARCHAR(24)  NOT NULL DEFAULT 'crud',
    parent_menu_id VARCHAR(128) NULL,
    gen_path       VARCHAR(256) NULL,
    remark         VARCHAR(512) NULL,
    created_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_gen_table_name (table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS gen_column
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    table_id       CHAR(36)     NOT NULL,
    column_name    VARCHAR(128) NOT NULL,
    column_comment VARCHAR(256) NOT NULL DEFAULT '',
    column_type    VARCHAR(128) NOT NULL,
    java_type      VARCHAR(64)  NOT NULL,
    java_field     VARCHAR(128) NOT NULL,
    is_pk          TINYINT(1)   NOT NULL DEFAULT 0,
    is_increment   TINYINT(1)   NOT NULL DEFAULT 0,
    is_required    TINYINT(1)   NOT NULL DEFAULT 0,
    is_insert      TINYINT(1)   NOT NULL DEFAULT 1,
    is_edit        TINYINT(1)   NOT NULL DEFAULT 1,
    is_list        TINYINT(1)   NOT NULL DEFAULT 1,
    is_query       TINYINT(1)   NOT NULL DEFAULT 0,
    query_type     VARCHAR(16)  NOT NULL DEFAULT 'EQ',
    html_type      VARCHAR(24)  NOT NULL DEFAULT 'input',
    dict_type      VARCHAR(128) NULL,
    sort           INT          NOT NULL DEFAULT 0,
    CONSTRAINT fk_gen_column_table FOREIGN KEY (table_id) REFERENCES gen_table (id) ON DELETE CASCADE,
    KEY idx_gen_column_table (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_notice
(
    id          CHAR(36)     NOT NULL PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    content     TEXT         NOT NULL,
    notice_type INT          NOT NULL DEFAULT 1,
    channels    JSON NULL,
    target_type INT NULL,
    target_ids  JSON NULL,
    status      INT          NOT NULL DEFAULT 0,
    create_name VARCHAR(64) NULL,
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_notice_status (status),
    KEY idx_notice_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_notice_send_log
(
    id            CHAR(36)     NOT NULL PRIMARY KEY,
    notice_id     CHAR(36)     NOT NULL,
    channel       VARCHAR(32)  NOT NULL,
    status        INT          NOT NULL,
    target_count  INT          NOT NULL DEFAULT 0,
    success_count INT          NOT NULL DEFAULT 0,
    error_msg     VARCHAR(512) NULL,
    send_time     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_notice_send_log_notice (notice_id, send_time DESC),
    CONSTRAINT fk_notice_send_log_notice FOREIGN KEY (notice_id) REFERENCES sys_notice (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_notice_user
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    notice_id  CHAR(36)     NOT NULL,
    user_id    CHAR(36)     NOT NULL,
    is_read    TINYINT      NOT NULL DEFAULT 0,
    read_time  DATETIME(3)  NULL,
    created_at DATETIME(3)  NOT NULL,
    CONSTRAINT uk_notice_user UNIQUE (notice_id, user_id),
    KEY idx_notice_user_user (user_id, is_read, created_at),
    CONSTRAINT fk_notice_user_notice FOREIGN KEY (notice_id) REFERENCES sys_notice (id) ON DELETE CASCADE,
    CONSTRAINT fk_notice_user_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_message
(
    id          CHAR(36)    NOT NULL PRIMARY KEY,
    sender_id   CHAR(36)    NOT NULL,
    receiver_id CHAR(36)    NOT NULL,
    content     TEXT        NOT NULL,
    msg_type    INT         NOT NULL DEFAULT 1,
    send_time   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_chat_message_pair (sender_id, receiver_id, send_time),
    CONSTRAINT fk_chat_message_sender FOREIGN KEY (sender_id) REFERENCES sys_user (id),
    CONSTRAINT fk_chat_message_receiver FOREIGN KEY (receiver_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_group
(
    id                CHAR(36)     NOT NULL PRIMARY KEY,
    name              VARCHAR(128) NOT NULL,
    owner_id          CHAR(36)     NOT NULL,
    last_message      VARCHAR(512) NULL,
    last_message_time DATETIME(3)  NULL,
    created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT fk_chat_group_owner FOREIGN KEY (owner_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_group_member
(
    group_id CHAR(36) NOT NULL,
    user_id  CHAR(36) NOT NULL,
    role     TINYINT  NOT NULL DEFAULT 0 COMMENT '0成员 1管理员',
    PRIMARY KEY (group_id, user_id),
    CONSTRAINT fk_chat_group_member_group FOREIGN KEY (group_id) REFERENCES chat_group (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_group_member_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_group_message
(
    id        CHAR(36)    NOT NULL PRIMARY KEY,
    group_id  CHAR(36)    NOT NULL,
    sender_id CHAR(36)    NOT NULL,
    content   TEXT        NOT NULL,
    msg_type  INT         NOT NULL DEFAULT 1,
    send_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_chat_group_message_group (group_id, send_time),
    CONSTRAINT fk_chat_group_message_group FOREIGN KEY (group_id) REFERENCES chat_group (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_group_message_sender FOREIGN KEY (sender_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_config_group
(
    group_code   VARCHAR(64)  NOT NULL PRIMARY KEY,
    group_name   VARCHAR(128) NOT NULL,
    config_value LONGTEXT     NOT NULL,
    updated_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_sms_log
(
    id          CHAR(36)     NOT NULL PRIMARY KEY,
    phone       VARCHAR(32)  NOT NULL,
    content     VARCHAR(512) NOT NULL,
    status      INT          NOT NULL DEFAULT 1,
    create_time DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    provider    VARCHAR(64)  NULL,
    result_msg  VARCHAR(512) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_file_config
(
    id           CHAR(36)     NOT NULL PRIMARY KEY,
    name         VARCHAR(128) NOT NULL,
    storage_type VARCHAR(32)  NOT NULL,
    is_master    TINYINT(1)   NOT NULL DEFAULT 0,
    endpoint     VARCHAR(512) NOT NULL DEFAULT '',
    bucket       VARCHAR(128) NOT NULL DEFAULT '',
    access_key   VARCHAR(256) NOT NULL DEFAULT '',
    secret_key   VARCHAR(256) NOT NULL DEFAULT '',
    region       VARCHAR(64)  NOT NULL DEFAULT '',
    domain       VARCHAR(512) NOT NULL DEFAULT '',
    remark       VARCHAR(512) NOT NULL DEFAULT '',
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_file_group
(
    id         VARCHAR(64)  NOT NULL PRIMARY KEY,
    name       VARCHAR(128) NOT NULL,
    created_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_file_group_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_file
(
    id           CHAR(36)      NOT NULL PRIMARY KEY,
    name         VARCHAR(256)  NOT NULL,
    url          VARCHAR(1024) NOT NULL,
    size         BIGINT        NOT NULL DEFAULT 0,
    storage_type VARCHAR(32)   NOT NULL DEFAULT 'local',
    group_id     VARCHAR(64)   NULL,
    mime_type    VARCHAR(128)  NULL,
    object_key   VARCHAR(512)  NULL,
    created_at   DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_file_group (group_id),
    KEY idx_file_name (name),
    CONSTRAINT fk_file_group FOREIGN KEY (group_id) REFERENCES sys_file_group (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_job
(
    id              CHAR(36)     NOT NULL PRIMARY KEY,
    job_name        VARCHAR(128) NOT NULL,
    job_group       VARCHAR(64)  NOT NULL DEFAULT 'DEFAULT',
    invoke_target   VARCHAR(512) NOT NULL,
    cron_expression VARCHAR(128) NOT NULL,
    misfire_policy  INT          NOT NULL DEFAULT 3,
    concurrent      INT          NOT NULL DEFAULT 1,
    status          INT          NOT NULL DEFAULT 0,
    remark          VARCHAR(512) NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_sys_job_name (job_name),
    KEY idx_sys_job_group_status (job_group, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_job_log
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    job_name       VARCHAR(128) NOT NULL,
    job_group      VARCHAR(64)  NOT NULL,
    invoke_target  VARCHAR(512) NOT NULL,
    job_message    VARCHAR(512) NOT NULL DEFAULT '',
    status         INT          NOT NULL DEFAULT 0,
    exception_info TEXT NULL,
    start_time     DATETIME(3)  NOT NULL,
    stop_time      DATETIME(3)  NOT NULL,
    KEY idx_sys_job_log_name (job_name, start_time DESC),
    KEY idx_sys_job_log_status (status, start_time DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_api_access_log
(
    id          CHAR(36)     NOT NULL PRIMARY KEY,
    api_path    VARCHAR(512) NOT NULL,
    method      VARCHAR(16)  NOT NULL,
    status_code INT          NOT NULL,
    success     INT          NOT NULL DEFAULT 1,
    cost_time   INT          NOT NULL DEFAULT 0,
    ip          VARCHAR(64)  NULL,
    user_id     BIGINT       NULL,
    start_time  DATETIME(3)  NOT NULL,
    end_time    DATETIME(3)  NULL,
    KEY idx_api_access_path (api_path, start_time DESC),
    KEY idx_api_access_time (start_time DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_user_oauth
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    user_id    CHAR(36)     NOT NULL,
    provider   VARCHAR(32)  NOT NULL,
    open_id    VARCHAR(128) NOT NULL,
    union_id   VARCHAR(128) NULL,
    created_at TIMESTAMP    NOT NULL,
    UNIQUE KEY uk_provider_open (provider, open_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_pay_order
(
    id                CHAR(36)     NOT NULL PRIMARY KEY,
    order_no          VARCHAR(64)  NOT NULL,
    channel           VARCHAR(16)  NOT NULL,
    amount_fen          INT          NOT NULL,
    subject           VARCHAR(128) NOT NULL,
    status            VARCHAR(16)  NOT NULL,
    provider_trade_no VARCHAR(64)  NULL,
    notify_raw        TEXT NULL,
    created_at        TIMESTAMP    NOT NULL,
    paid_at           TIMESTAMP    NULL,
    refund_at         TIMESTAMP    NULL,
    UNIQUE KEY uk_pay_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_server
(
    id                CHAR(36)     NOT NULL PRIMARY KEY,
    name              VARCHAR(128) NOT NULL,
    host              VARCHAR(255) NOT NULL,
    port              INT          NOT NULL DEFAULT 22,
    username          VARCHAR(128) NOT NULL,
    auth_type         INT          NOT NULL DEFAULT 1 COMMENT '1-密码 2-密钥',
    password          VARCHAR(512) NULL,
    private_key       TEXT NULL,
    passphrase        VARCHAR(512) NULL,
    description       VARCHAR(512) NULL,
    status            INT          NOT NULL DEFAULT 1 COMMENT '0-禁用 1-启用',
    sort              INT          NOT NULL DEFAULT 0,
    last_connect_time DATETIME(3)  NULL,
    created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    KEY idx_sys_server_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_user_role_user ON sys_user_role (user_id);
CREATE INDEX idx_navigation_parent ON sys_navigation (parent_id);
CREATE INDEX idx_navigation_sort ON sys_navigation (sort);

-- ---------------------------------------------------------------------------
-- 必要种子数据
-- ---------------------------------------------------------------------------

INSERT IGNORE INTO sys_dept (id, parent_id, name, sort)
VALUES ('0190f6c4-6200-7000-8000-000000000501', NULL, '默认组织', 1);

INSERT IGNORE INTO sys_user (id, username, password_hash, display_name, email, status, dept_id)
VALUES ('0190f6c4-6200-7000-8000-000000000101', 'admin',
        '{bcrypt}$2b$10$2T0SmI.TXZd7QA44SU0XAOVM4msfhmgeVFWFFSLC88DZmec4jQXPG',
        '管理员', 'admin@somirk.dev', 'ACTIVE', '0190f6c4-6200-7000-8000-000000000501');

INSERT IGNORE INTO sys_role (id, code, name, built_in)
VALUES ('0190f6c4-6200-7000-8000-000000000401', 'admin', '超级管理员', 1),
       ('0190f6c4-6200-7000-8000-000000000402', 'user', '普通用户', 1);

INSERT IGNORE INTO sys_permission (id, code, name, type) VALUES
('0190f6c4-6200-7000-8000-000000000201', 'dashboard:view', '控制台', 'MENU'),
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
('0190f6c4-6200-7000-8000-000000000362', 'system:operlog:delete', '删除操作日志', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000371', 'system:loginlog:list', '登录日志', 'API'),
('0190f6c4-6200-7000-8000-000000000372', 'system:loginlog:delete', '删除登录日志', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000387', 'monitor:online:list', '在线用户列表', 'API'),
('0190f6c4-6200-7000-8000-000000000388', 'monitor:online:kick', '强制下线', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000391', 'message:notice:list', '通知列表', 'API'),
('0190f6c4-6200-7000-8000-000000000392', 'message:notice:add', '新增通知', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000393', 'message:notice:edit', '编辑通知', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000394', 'message:notice:delete', '删除通知', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000395', 'message:chat:view', '即时聊天', 'API'),
('0190f6c4-6200-7000-8000-000000000411', 'system:settings:view', '系统配置查看', 'API'),
('0190f6c4-6200-7000-8000-000000000412', 'system:settings:edit', '系统配置编辑', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000413', 'system:fileconfig:list', '文件存储配置列表', 'API'),
('0190f6c4-6200-7000-8000-000000000414', 'system:fileconfig:edit', '文件存储配置编辑', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000415', 'system:file:list', '文件列表', 'API'),
('0190f6c4-6200-7000-8000-000000000416', 'system:file:upload', '文件上传', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000417', 'system:file:delete', '文件删除', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000421', 'monitor:job:list', '定时任务列表', 'API'),
('0190f6c4-6200-7000-8000-000000000422', 'monitor:job:add', '新增定时任务', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000423', 'monitor:job:edit', '编辑定时任务', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000424', 'monitor:job:delete', '删除定时任务', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000425', 'monitor:job:run', '执行定时任务', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000426', 'monitor:cache:view', '缓存监控', 'API'),
('0190f6c4-6200-7000-8000-000000000427', 'monitor:server:view', '服务监控', 'API'),
('0190f6c4-6200-7000-8000-000000000428', 'monitor:api:view', 'API访问统计', 'API'),
('0190f6c4-6200-7000-8000-000000000431', 'dev:codegen:view', '代码生成查看', 'MENU'),
('0190f6c4-6200-7000-8000-000000000432', 'dev:codegen:import', '代码生成导入', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000433', 'dev:codegen:edit', '代码生成编辑', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000434', 'dev:codegen:remove', '代码生成删除', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000435', 'dev:codegen:preview', '代码生成预览', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000436', 'dev:codegen:generate', '代码生成执行', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000441', 'monitor:server-manager:list', '服务器管理列表', 'API'),
('0190f6c4-6200-7000-8000-000000000442', 'monitor:server-manager:add', '新增服务器', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000443', 'monitor:server-manager:edit', '编辑服务器', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000444', 'monitor:server-manager:delete', '删除服务器', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000445', 'monitor:server-manager:test', '测试服务器连接', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000446', 'monitor:server-manager:connect', 'SSH终端连接', 'ACTION'),
('0190f6c4-6200-7000-8000-000000000447', 'monitor:druid:list', 'SQL监控', 'API');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id FROM sys_permission;

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES ('0190f6c4-6200-7000-8000-000000000402', '0190f6c4-6200-7000-8000-000000000201');

INSERT IGNORE INTO sys_user_role (user_id, role_id)
VALUES ('0190f6c4-6200-7000-8000-000000000101', '0190f6c4-6200-7000-8000-000000000401');

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible) VALUES
('nav-dashboard', NULL, '首页', '/', 'HomeOutline', NULL, 'ROUTE', 1, 1),
('nav-system', NULL, '系统管理', NULL, 'SettingsOutline', NULL, 'DIR', 10, 1),
('nav-user', 'nav-system', '用户管理', '/system/user', 'PersonOutline', 'system:user:list', 'ROUTE', 11, 1),
('nav-role', 'nav-system', '角色管理', '/system/role', 'PeopleOutline', 'system:role:list', 'ROUTE', 12, 1),
('nav-menu', 'nav-system', '菜单管理', '/system/menu', 'MenuOutline', 'system:menu:list', 'ROUTE', 13, 1),
('nav-dict', 'nav-system', '字典管理', '/system/dict', 'BookOutline', 'system:dict:list', 'ROUTE', 14, 1),
('nav-settings', 'nav-system', '系统配置', '/system/settings', 'OptionsOutline', 'system:settings:view', 'ROUTE', 15, 1),
('nav-log', NULL, '系统日志', NULL, 'DocumentTextOutline', NULL, 'DIR', 20, 1),
('nav-oper-log', 'nav-log', '操作日志', '/log/operlog', 'ListOutline', 'system:operlog:list', 'ROUTE', 21, 1),
('nav-login-log', 'nav-log', '登录日志', '/log/loginlog', 'LogInOutline', 'system:loginlog:list', 'ROUTE', 22, 1),
('nav-monitor', NULL, '系统监控', NULL, 'PulseOutline', NULL, 'DIR', 30, 1),
('nav-online', 'nav-monitor', '在线用户', '/monitor/online', 'PeopleCircleOutline', 'monitor:online:list', 'ROUTE', 31, 1),
('nav-job', 'nav-monitor', '定时任务', '/monitor/job', 'TimerOutline', 'monitor:job:list', 'ROUTE', 32, 1),
('nav-cache', 'nav-monitor', '缓存监控', '/monitor/cache', 'LayersOutline', 'monitor:cache:view', 'ROUTE', 33, 1),
('nav-server', 'nav-monitor', '服务监控', '/monitor/server', 'HardwareChipOutline', 'monitor:server:view', 'ROUTE', 34, 1),
('nav-api', 'nav-monitor', 'API访问统计', '/monitor/api-access', 'AnalyticsOutline', 'monitor:api:view', 'ROUTE', 35, 1),
('nav-server-manager', 'nav-monitor', '服务器管理', '/monitor/server-manager', 'ServerOutline', 'monitor:server-manager:list', 'ROUTE', 36, 1),
('nav-druid', 'nav-monitor', 'SQL监控', '/monitor/druid', 'PieChartOutline', 'monitor:druid:list', 'ROUTE', 37, 1),
('nav-file', NULL, '文件管理', NULL, 'FolderOpenOutline', NULL, 'DIR', 40, 1),
('nav-file-list', 'nav-file', '文件列表', '/file/list', 'DocumentsOutline', 'system:file:list', 'ROUTE', 41, 1),
('nav-message', NULL, '消息中心', NULL, 'NotificationsOutline', NULL, 'DIR', 50, 1),
('nav-notice', 'nav-message', '系统通知', '/message/notice', 'MegaphoneOutline', 'message:notice:list', 'ROUTE', 51, 1),
('nav-chat', 'nav-message', '即时聊天', '/message/chat', 'ChatbubbleOutline', 'message:chat:view', 'ROUTE', 52, 1),
('nav-dev', NULL, '开发工具', NULL, 'HammerOutline', NULL, 'DIR', 90, 1),
('nav-codegen', 'nav-dev', '代码生成', '/tool/gen', 'CodeSlashOutline', 'dev:codegen:view', 'ROUTE', 91, 1);

INSERT IGNORE INTO sys_dict_type (id, code, name, remark) VALUES
('0190f6c4-6200-7000-8000-000000000601', 'sys_user_status', '用户状态', '启用/停用/待审核'),
('0190f6c4-6200-7000-8000-000000000602', 'sys_normal_disable', '通用状态', '正常/停用');

INSERT IGNORE INTO sys_dict_data (id, type_code, label, value, sort) VALUES
('0190f6c4-6200-7000-8000-000000000611', 'sys_user_status', '正常', 'ACTIVE', 1),
('0190f6c4-6200-7000-8000-000000000612', 'sys_user_status', '停用', 'DISABLED', 2),
('0190f6c4-6200-7000-8000-000000000615', 'sys_user_status', '待审核', 'PENDING', 3),
('0190f6c4-6200-7000-8000-000000000616', 'sys_user_status', '审核拒绝', 'REJECTED', 4),
('0190f6c4-6200-7000-8000-000000000613', 'sys_normal_disable', '正常', 'ACTIVE', 1),
('0190f6c4-6200-7000-8000-000000000614', 'sys_normal_disable', '停用', 'DISABLED', 2);

INSERT IGNORE INTO sys_config (id, config_key, config_value, name, remark) VALUES
('0190f6c4-6200-7000-8000-000000000621', 'sys.site.name', 'Somirk Admin', '站点名称', '登录页标题'),
('0190f6c4-6200-7000-8000-000000000622', 'sys.user.initPassword', 'Somirk@2026', '初始密码', '新建用户默认密码'),
('0190f6c4-6200-7000-8000-000000000631', 'auth.register',
 '{"enabled":true,"needAudit":true,"defaultRole":"user"}', '注册配置', '开放注册、审核策略、默认角色'),
('0190f6c4-6200-7000-8000-000000000632', 'auth.login',
 '{"captchaEnabled":false,"maxRetryCount":5,"lockTime":30,"rememberMe":true}', '登录配置', '验证码、重试锁定、记住我');

INSERT IGNORE INTO sys_config_group (group_code, group_name, config_value) VALUES
('system', '系统配置',
 '{"siteName":"Somirk Admin","siteDescription":"个人开发者快速二开脚手架","siteLogo":"","copyright":"© Somirk","icp":"","repositoryUrl":"https://gitee.com/lancemorii-git/somirk-admin.git","contactWechat":"15035267995","contactEmail":"15035267995@163.com","authorName":"Somirk","authorBio":"","authorAvatarUrl":"","watermarkEnabled":false,"watermarkType":"username","watermarkCustomText":"","watermarkOpacity":0.1}'),
('register', '注册配置',
 '{"enabled":true,"verifyEmail":false,"verifyPhone":false,"defaultRole":"user","needAudit":true}'),
('login', '登录配置',
 '{"captchaEnabled":true,"captchaType":"image","maxRetryCount":5,"lockTime":30,"rememberMe":true}'),
('password', '密码配置',
 '{"minLength":6,"maxLength":20,"requireUppercase":false,"requireLowercase":false,"requireNumber":true,"requireSpecial":false,"expireDays":0}'),
('email', '邮件配置',
 '{"enabled":false,"host":"smtp.qq.com","port":465,"username":"","password":"","fromName":"Somirk","ssl":true}'),
('emailTemplate', '邮件模板',
 '{"verifyCode":"验证码：{code}","resetPassword":"重置码：{code}","welcome":"欢迎加入 {siteName}"}'),
('sms', '短信配置',
 '{"enabled":false,"provider":"aliyun","accessKeyId":"","accessKeySecret":"","signName":"","tencentAppId":"","templateVerifyCode":"","templateResetPassword":"","templateNotice":""}'),
('storage', '文件存储',
 '{"provider":"local","domain":"","localPath":"./uploads","maxSize":100,"allowTypes":"jpg,jpeg,png,gif,webp,bmp,ico,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,md,zip,rar,7z,mp3,mp4,avi,mov","minioEndpoint":"","minioAccessKey":"","minioSecretKey":"","minioBucket":"","aliyunEndpoint":"","aliyunAccessKey":"","aliyunSecretKey":"","aliyunBucket":"","tencentSecretId":"","tencentSecretKey":"","tencentBucket":"","tencentRegion":"","rustfsEndpoint":"","rustfsAccessKey":"","rustfsSecretKey":"","rustfsBucket":""}'),
('push', '推送配置',
 '{"dingtalk":{"signName":"","tokenId":""},"feishu":{"signName":"","tokenId":""},"wechat_work":{"signName":"","tokenId":""}}'),
('thirdParty', '第三方登录',
 '{"wechat":{"enabled":false,"appId":"","appSecret":""},"alipay":{"enabled":false,"appId":"","privateKey":"","publicKey":""},"github":{"enabled":false,"clientId":"","clientSecret":""}}'),
('payment', '支付配置',
 '{"wechatPay":{"enabled":false,"mchId":"","appId":"","apiV3Key":"","privateKey":"","certSerialNo":"","notifyUrl":""},"alipay":{"enabled":false,"appId":"","privateKey":"","publicKey":"","signType":"RSA2","gatewayUrl":"https://openapi.alipay.com/gateway.do","notifyUrl":""}}'),
('security', '安全配置',
 '{"encryptEnabled":false,"encryptScope":"partial","encryptPublicKey":"","encryptPrivateKey":"","disableDevtool":false,"tokenName":"Authorization","tokenTimeout":86400,"tokenActiveTimeout":86400,"tokenIsConcurrent":true,"tokenIsShare":true,"tokenStyle":"uuid","tokenIsLog":false,"tokenIsReadHeader":true,"tokenIsPrint":false,"sessionTimeout":86400,"concurrentLogin":true}');

INSERT IGNORE INTO sys_job (id, job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, remark, created_at)
VALUES
('0190f6c4-6200-7000-8000-000000000801', '清理临时文件', 'DEFAULT', 'cleanupTask.run()', '0 0 2 * * ?', 3, 1, 1, '每日凌晨清理临时目录', '2026-07-01 10:00:00.000'),
('0190f6c4-6200-7000-8000-000000000802', '同步站点配置', 'DEFAULT', 'siteConfigTask.refresh()', '0 */30 * * * ?', 3, 1, 1, '每 30 分钟刷新配置缓存', '2026-07-01 10:00:00.000');

SET FOREIGN_KEY_CHECKS = 1;
