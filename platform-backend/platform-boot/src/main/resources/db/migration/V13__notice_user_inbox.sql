CREATE TABLE IF NOT EXISTS sys_notice_user
(
    id         CHAR(36)     NOT NULL PRIMARY KEY,
    notice_id  CHAR(36)     NOT NULL,
    user_id    CHAR(36)     NOT NULL,
    is_read    TINYINT      NOT NULL DEFAULT 0,
    read_time  DATETIME(3)  NULL,
    created_at DATETIME(3)  NOT NULL,
    CONSTRAINT uk_notice_user UNIQUE (notice_id, user_id),
    CONSTRAINT fk_notice_user_notice FOREIGN KEY (notice_id) REFERENCES sys_notice (id) ON DELETE CASCADE,
    CONSTRAINT fk_notice_user_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_notice_user' AND INDEX_NAME = 'idx_notice_user_user') = 0,
    'CREATE INDEX idx_notice_user_user ON sys_notice_user (user_id, is_read, created_at)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
