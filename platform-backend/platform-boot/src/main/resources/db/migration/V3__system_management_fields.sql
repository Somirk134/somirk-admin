-- 幂等迁移：列已存在时跳过，避免重复执行报错

-- sys_user.gender
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'gender') = 0,
    'ALTER TABLE sys_user ADD COLUMN gender TINYINT NOT NULL DEFAULT 0 COMMENT ''0=未知, 1=男, 2=女'' AFTER phone',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- sys_user.is_quit
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'is_quit') = 0,
    'ALTER TABLE sys_user ADD COLUMN is_quit TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''是否离职'' AFTER status',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- sys_role.data_scope
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_role' AND COLUMN_NAME = 'data_scope') = 0,
    'ALTER TABLE sys_role ADD COLUMN data_scope VARCHAR(24) NOT NULL DEFAULT ''ALL'' COMMENT ''ALL=全部数据, SELF=仅本人'' AFTER built_in',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- sys_role.sort
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_role' AND COLUMN_NAME = 'sort') = 0,
    'ALTER TABLE sys_role ADD COLUMN sort INT NOT NULL DEFAULT 0 AFTER data_scope',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- sys_role.status
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_role' AND COLUMN_NAME = 'status') = 0,
    'ALTER TABLE sys_role ADD COLUMN status VARCHAR(24) NOT NULL DEFAULT ''ACTIVE'' AFTER sort',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- sys_role.remark
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_role' AND COLUMN_NAME = 'remark') = 0,
    'ALTER TABLE sys_role ADD COLUMN remark VARCHAR(512) NULL AFTER status',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 用户状态字典：审核拒绝
INSERT IGNORE INTO sys_dict_data (id, type_code, label, value, sort)
VALUES ('0190f6c4-6200-7000-8000-000000000616', 'sys_user_status', '审核拒绝', 'REJECTED', 4);
