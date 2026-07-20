CREATE TABLE IF NOT EXISTS sys_notice
(
    id          CHAR(36)     NOT NULL PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    content     TEXT         NOT NULL,
    notice_type INT          NOT NULL DEFAULT 1,
    channels    JSON         NULL,
    target_type INT          NULL,
    target_ids  JSON         NULL,
    status      INT          NOT NULL DEFAULT 0,
    create_name VARCHAR(64)  NULL,
    created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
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
    CONSTRAINT fk_notice_send_log_notice FOREIGN KEY (notice_id) REFERENCES sys_notice (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS chat_message
(
    id          CHAR(36)    NOT NULL PRIMARY KEY,
    sender_id   CHAR(36)    NOT NULL,
    receiver_id CHAR(36)    NOT NULL,
    content     TEXT        NOT NULL,
    msg_type    INT         NOT NULL DEFAULT 1,
    send_time   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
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
    CONSTRAINT fk_chat_group_message_group FOREIGN KEY (group_id) REFERENCES chat_group (id) ON DELETE CASCADE,
    CONSTRAINT fk_chat_group_message_sender FOREIGN KEY (sender_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_notice' AND INDEX_NAME = 'idx_notice_status') = 0,
    'CREATE INDEX idx_notice_status ON sys_notice (status)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_notice' AND INDEX_NAME = 'idx_notice_created') = 0,
    'CREATE INDEX idx_notice_created ON sys_notice (created_at DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_notice_send_log' AND INDEX_NAME = 'idx_notice_send_log_notice') = 0,
    'CREATE INDEX idx_notice_send_log_notice ON sys_notice_send_log (notice_id, send_time DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'chat_message' AND INDEX_NAME = 'idx_chat_message_pair') = 0,
    'CREATE INDEX idx_chat_message_pair ON chat_message (sender_id, receiver_id, send_time)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'chat_group_message' AND INDEX_NAME = 'idx_chat_group_message_group') = 0,
    'CREATE INDEX idx_chat_group_message_group ON chat_group_message (group_id, send_time)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000391', 'message:notice:list', '通知列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000392', 'message:notice:add', '新增通知', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000393', 'message:notice:edit', '编辑通知', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000394', 'message:notice:delete', '删除通知', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000395', 'message:chat:view', '即时聊天', 'API');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000391'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000392'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000393'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000394'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000395');

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES ('message', NULL, '消息中心', NULL, 'chatbubbles', NULL, 'DIR', 50, 1),
       ('message-notice', 'message', '系统通知', '/message/notice', 'megaphone', 'message:notice:list', 'ROUTE', 51, 1),
       ('message-chat', 'message', '即时聊天', '/message/chat', 'chatbubble', 'message:chat:view', 'ROUTE', 52, 1);

INSERT IGNORE INTO sys_user (id, username, password_hash, display_name, email, status, dept_id)
VALUES ('0190f6c4-6200-7000-8000-000000000102', 'demo',
        '{bcrypt}$2b$10$2T0SmI.TXZd7QA44SU0XAOVM4msfhmgeVFWFFSLC88DZmec4jQXPG', '演示用户', 'demo@somirk.dev', 'ACTIVE',
        '0190f6c4-6200-7000-8000-000000000502'),
       ('0190f6c4-6200-7000-8000-000000000103', 'keevi',
        '{bcrypt}$2b$10$2T0SmI.TXZd7QA44SU0XAOVM4msfhmgeVFWFFSLC88DZmec4jQXPG', 'Keevi', 'keevi@somirk.dev', 'ACTIVE',
        '0190f6c4-6200-7000-8000-000000000502');

INSERT IGNORE INTO sys_notice (id, title, content, notice_type, channels, target_type, target_ids, status, create_name, created_at)
VALUES ('0190f6c4-6200-7000-8000-000000000901', '欢迎使用 Somirk Studio',
        '这是面向个人开发者的后台脚手架，聚焦常用模块与 Mock 演示。', 1, JSON_ARRAY('station'), 3, JSON_ARRAY(), 1, 'admin',
        '2026-07-20 08:00:00'),
       ('0190f6c4-6200-7000-8000-000000000902', 'v0.2 模块升级说明',
        '系统日志、监控、文件、通知、代码生成已按 Mars 交互重做，并保留 Somirk 品牌视觉。', 2, JSON_ARRAY('station', 'email'), 3,
        JSON_ARRAY(), 1, 'admin', '2026-07-20 10:00:00'),
       ('0190f6c4-6200-7000-8000-000000000903', '待发布通知草稿', '这是一条草稿通知，发布后才会推送给用户。', 1, JSON_ARRAY('station'), 3,
        JSON_ARRAY(), 0, 'admin', '2026-07-20 11:00:00');

INSERT IGNORE INTO sys_notice_send_log (id, notice_id, channel, status, target_count, success_count, error_msg, send_time)
VALUES ('0190f6c4-6200-7000-8000-000000000911', '0190f6c4-6200-7000-8000-000000000901', 'station', 1, 3, 3, '',
        '2026-07-20 08:01:00'),
       ('0190f6c4-6200-7000-8000-000000000912', '0190f6c4-6200-7000-8000-000000000902', 'station', 1, 3, 3, '',
        '2026-07-20 10:01:00'),
       ('0190f6c4-6200-7000-8000-000000000913', '0190f6c4-6200-7000-8000-000000000902', 'email', 2, 3, 1,
        'SMTP 未配置', '2026-07-20 10:01:05');

INSERT IGNORE INTO chat_message (id, sender_id, receiver_id, content, msg_type, send_time)
VALUES ('0190f6c4-6200-7000-8000-000000000921', '0190f6c4-6200-7000-8000-000000000102',
        '0190f6c4-6200-7000-8000-000000000101', '你好，管理员', 1, '2026-07-20 11:20:00'),
       ('0190f6c4-6200-7000-8000-000000000922', '0190f6c4-6200-7000-8000-000000000101',
        '0190f6c4-6200-7000-8000-000000000102', '你好，有什么可以帮你？', 1, '2026-07-20 11:22:00'),
       ('0190f6c4-6200-7000-8000-000000000923', '0190f6c4-6200-7000-8000-000000000102',
        '0190f6c4-6200-7000-8000-000000000101', '好的，收到', 1, '2026-07-20 11:30:00'),
       ('0190f6c4-6200-7000-8000-000000000924', '0190f6c4-6200-7000-8000-000000000103',
        '0190f6c4-6200-7000-8000-000000000101', '项目进度更新了', 1, '2026-07-19 18:10:00'),
       ('0190f6c4-6200-7000-8000-000000000925', '0190f6c4-6200-7000-8000-000000000101',
        '0190f6c4-6200-7000-8000-000000000103', '收到，辛苦了', 1, '2026-07-19 18:15:00'),
       ('0190f6c4-6200-7000-8000-000000000926', '0190f6c4-6200-7000-8000-000000000103',
        '0190f6c4-6200-7000-8000-000000000101', '明天见', 1, '2026-07-19 18:20:00');

INSERT IGNORE INTO chat_group (id, name, owner_id, last_message, last_message_time, created_at)
VALUES ('0190f6c4-6200-7000-8000-000000000931', '开发小组', '0190f6c4-6200-7000-8000-000000000101', '版本已发布',
        '2026-07-20 09:00:00', '2026-07-20 08:00:00');

INSERT IGNORE INTO chat_group_member (group_id, user_id)
VALUES ('0190f6c4-6200-7000-8000-000000000931', '0190f6c4-6200-7000-8000-000000000101'),
       ('0190f6c4-6200-7000-8000-000000000931', '0190f6c4-6200-7000-8000-000000000102'),
       ('0190f6c4-6200-7000-8000-000000000931', '0190f6c4-6200-7000-8000-000000000103');

INSERT IGNORE INTO chat_group_message (id, group_id, sender_id, content, msg_type, send_time)
VALUES ('0190f6c4-6200-7000-8000-000000000941', '0190f6c4-6200-7000-8000-000000000931',
        '0190f6c4-6200-7000-8000-000000000101', '大家下午好', 1, '2026-07-20 08:50:00'),
       ('0190f6c4-6200-7000-8000-000000000942', '0190f6c4-6200-7000-8000-000000000931',
        '0190f6c4-6200-7000-8000-000000000102', '下午好', 1, '2026-07-20 08:52:00'),
       ('0190f6c4-6200-7000-8000-000000000943', '0190f6c4-6200-7000-8000-000000000931',
        '0190f6c4-6200-7000-8000-000000000103', '版本已发布', 1, '2026-07-20 09:00:00');
