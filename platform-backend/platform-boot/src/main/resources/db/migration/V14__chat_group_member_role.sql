SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'chat_group_member' AND COLUMN_NAME = 'role') = 0,
    'ALTER TABLE chat_group_member ADD COLUMN role TINYINT NOT NULL DEFAULT 0 COMMENT ''0成员 1管理员''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
