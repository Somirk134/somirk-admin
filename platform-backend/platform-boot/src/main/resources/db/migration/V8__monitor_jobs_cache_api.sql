-- Monitor: 定时任务 / API 访问（缓存与服务监控为运行时采集，无持久表）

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
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sys_job_log
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    job_name       VARCHAR(128) NOT NULL,
    job_group      VARCHAR(64)  NOT NULL,
    invoke_target  VARCHAR(512) NOT NULL,
    job_message    VARCHAR(512) NOT NULL DEFAULT '',
    status         INT          NOT NULL DEFAULT 0,
    exception_info TEXT         NULL,
    start_time     DATETIME(3)  NOT NULL,
    stop_time      DATETIME(3)  NOT NULL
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
    end_time    DATETIME(3)  NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_job' AND INDEX_NAME = 'idx_sys_job_name') = 0,
    'CREATE INDEX idx_sys_job_name ON sys_job (job_name)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_job' AND INDEX_NAME = 'idx_sys_job_group_status') = 0,
    'CREATE INDEX idx_sys_job_group_status ON sys_job (job_group, status)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_job_log' AND INDEX_NAME = 'idx_sys_job_log_name') = 0,
    'CREATE INDEX idx_sys_job_log_name ON sys_job_log (job_name, start_time DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_job_log' AND INDEX_NAME = 'idx_sys_job_log_status') = 0,
    'CREATE INDEX idx_sys_job_log_status ON sys_job_log (status, start_time DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_api_access_log' AND INDEX_NAME = 'idx_api_access_path') = 0,
    'CREATE INDEX idx_api_access_path ON sys_api_access_log (api_path, start_time DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @sql = IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_api_access_log' AND INDEX_NAME = 'idx_api_access_time') = 0,
    'CREATE INDEX idx_api_access_time ON sys_api_access_log (start_time DESC)',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000421', 'monitor:job:list', '定时任务列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000422', 'monitor:job:add', '新增定时任务', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000423', 'monitor:job:edit', '编辑定时任务', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000424', 'monitor:job:delete', '删除定时任务', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000425', 'monitor:job:run', '执行定时任务', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000426', 'monitor:cache:view', '缓存监控', 'API'),
       ('0190f6c4-6200-7000-8000-000000000427', 'monitor:server:view', '服务监控', 'API'),
       ('0190f6c4-6200-7000-8000-000000000428', 'monitor:api:view', 'API访问统计', 'API');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000421'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000422'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000423'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000424'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000425'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000426'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000427'),
       ('0190f6c4-6200-7000-8000-000000000401', '0190f6c4-6200-7000-8000-000000000428');

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES ('monitor', NULL, '监控中心', NULL, 'PulseOutline', NULL, 'DIR', 30, 1),
       ('monitor-job', 'monitor', '定时任务', '/monitor/job', 'TimerOutline', 'monitor:job:list', 'ROUTE', 32, 1),
       ('monitor-cache', 'monitor', '缓存监控', '/monitor/cache', 'LayersOutline', 'monitor:cache:view', 'ROUTE', 33, 1),
       ('monitor-server', 'monitor', '服务监控', '/monitor/server', 'HardwareChipOutline', 'monitor:server:view', 'ROUTE', 34, 1),
       ('monitor-api', 'monitor', 'API访问统计', '/monitor/api-access', 'AnalyticsOutline', 'monitor:api:view', 'ROUTE', 35, 1);

INSERT IGNORE INTO sys_job (id, job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, remark, created_at)
VALUES ('0190f6c4-6200-7000-8000-000000000801', '清理临时文件', 'DEFAULT', 'cleanupTask.run()', '0 0 2 * * ?', 3, 1, 1,
        '每日凌晨清理临时目录', '2026-07-01 10:00:00.000'),
       ('0190f6c4-6200-7000-8000-000000000802', '同步站点配置', 'DEFAULT', 'siteConfigTask.refresh()', '0 */30 * * * ?', 3, 1, 1,
        '每 30 分钟刷新配置缓存', '2026-07-01 10:00:00.000'),
       ('0190f6c4-6200-7000-8000-000000000803', '清理操作日志', 'SYSTEM', 'logCleanupTask.cleanOperLog()', '0 0 3 * * ?', 2, 1, 0,
        '保留近 90 天操作日志', '2026-07-05 14:20:00.000');

INSERT IGNORE INTO sys_job_log (id, job_name, job_group, invoke_target, job_message, status, exception_info, start_time, stop_time)
VALUES ('0190f6c4-6200-7000-8000-000000000811', '清理临时文件', 'DEFAULT', 'cleanupTask.run()', '执行成功', 0, '',
        '2026-07-20 02:00:01.000', '2026-07-20 02:00:03.000'),
       ('0190f6c4-6200-7000-8000-000000000812', '同步站点配置', 'DEFAULT', 'siteConfigTask.refresh()', '执行成功', 0, '',
        '2026-07-20 12:00:00.000', '2026-07-20 12:00:02.000'),
       ('0190f6c4-6200-7000-8000-000000000813', '同步站点配置', 'DEFAULT', 'siteConfigTask.refresh()', '执行失败', 1, 'Connection timeout',
        '2026-07-20 11:30:00.000', '2026-07-20 11:30:15.000'),
       ('0190f6c4-6200-7000-8000-000000000814', '清理操作日志', 'SYSTEM', 'logCleanupTask.cleanOperLog()', '执行成功', 0, '',
        '2026-07-19 03:00:01.000', '2026-07-19 03:00:08.000'),
       ('0190f6c4-6200-7000-8000-000000000815', '清理临时文件', 'DEFAULT', 'cleanupTask.run()', '执行成功', 0, '',
        '2026-07-19 02:00:01.000', '2026-07-19 02:00:02.000'),
       ('0190f6c4-6200-7000-8000-000000000816', '同步站点配置', 'DEFAULT', 'siteConfigTask.refresh()', '执行成功', 0, '',
        '2026-07-19 12:00:00.000', '2026-07-19 12:00:01.000'),
       ('0190f6c4-6200-7000-8000-000000000817', '清理临时文件', 'DEFAULT', 'cleanupTask.run()', '执行失败', 1, 'Disk full',
        '2026-07-18 02:00:01.000', '2026-07-18 02:00:04.000'),
       ('0190f6c4-6200-7000-8000-000000000818', '同步站点配置', 'DEFAULT', 'siteConfigTask.refresh()', '执行成功', 0, '',
        '2026-07-18 12:00:00.000', '2026-07-18 12:00:02.000');

INSERT IGNORE INTO sys_api_access_log (id, api_path, method, status_code, success, cost_time, ip, user_id, start_time, end_time)
VALUES ('0190f6c4-6200-7000-8000-000000000901', '/api/v1/system/users', 'GET', 200, 1, 20, '127.0.0.1', 1, '2026-07-14 08:00:00.000', '2026-07-14 08:00:00.020'),
       ('0190f6c4-6200-7000-8000-000000000902', '/api/v1/monitor/online', 'POST', 200, 1, 33, '192.168.1.8', 2, '2026-07-15 09:07:00.000', '2026-07-15 09:07:00.033'),
       ('0190f6c4-6200-7000-8000-000000000903', '/api/v1/files', 'PUT', 200, 1, 46, '127.0.0.1', 3, '2026-07-16 10:14:00.000', '2026-07-16 10:14:00.046'),
       ('0190f6c4-6200-7000-8000-000000000904', '/api/v1/notices', 'DELETE', 200, 1, 59, '192.168.1.8', 1, '2026-07-17 11:21:00.000', '2026-07-17 11:21:00.059'),
       ('0190f6c4-6200-7000-8000-000000000905', '/api/v1/auth/login', 'GET', 200, 1, 72, '127.0.0.1', 2, '2026-07-18 12:28:00.000', '2026-07-18 12:28:00.072'),
       ('0190f6c4-6200-7000-8000-000000000906', '/api/v1/config-groups', 'POST', 200, 1, 85, '192.168.1.8', 3, '2026-07-19 13:35:00.000', '2026-07-19 13:35:00.085'),
       ('0190f6c4-6200-7000-8000-000000000907', '/api/v1/system/users', 'PUT', 200, 1, 98, '127.0.0.1', 1, '2026-07-20 14:42:00.000', '2026-07-20 14:42:00.098'),
       ('0190f6c4-6200-7000-8000-000000000908', '/api/v1/monitor/online', 'DELETE', 200, 1, 111, '192.168.1.8', 2, '2026-07-14 15:49:00.000', '2026-07-14 15:49:00.111'),
       ('0190f6c4-6200-7000-8000-000000000909', '/api/v1/files', 'GET', 500, 0, 124, '127.0.0.1', 3, '2026-07-15 16:56:00.000', '2026-07-15 16:56:00.124'),
       ('0190f6c4-6200-7000-8000-000000000910', '/api/v1/notices', 'POST', 200, 1, 137, '192.168.1.8', 1, '2026-07-16 08:03:00.000', '2026-07-16 08:03:00.137'),
       ('0190f6c4-6200-7000-8000-000000000911', '/api/v1/auth/login', 'PUT', 200, 1, 150, '127.0.0.1', 2, '2026-07-17 09:10:00.000', '2026-07-17 09:10:00.150'),
       ('0190f6c4-6200-7000-8000-000000000912', '/api/v1/config-groups', 'DELETE', 200, 1, 163, '192.168.1.8', 3, '2026-07-18 10:17:00.000', '2026-07-18 10:17:00.163'),
       ('0190f6c4-6200-7000-8000-000000000913', '/api/v1/system/users', 'GET', 200, 1, 176, '127.0.0.1', 1, '2026-07-19 11:24:00.000', '2026-07-19 11:24:00.176'),
       ('0190f6c4-6200-7000-8000-000000000914', '/api/v1/monitor/online', 'POST', 200, 1, 189, '192.168.1.8', 2, '2026-07-20 12:31:00.000', '2026-07-20 12:31:00.189'),
       ('0190f6c4-6200-7000-8000-000000000915', '/api/v1/files', 'PUT', 200, 1, 202, '127.0.0.1', 3, '2026-07-14 13:38:00.000', '2026-07-14 13:38:00.202'),
       ('0190f6c4-6200-7000-8000-000000000916', '/api/v1/notices', 'DELETE', 200, 1, 215, '192.168.1.8', 1, '2026-07-15 14:45:00.000', '2026-07-15 14:45:00.215'),
       ('0190f6c4-6200-7000-8000-000000000917', '/api/v1/auth/login', 'GET', 200, 1, 228, '127.0.0.1', 2, '2026-07-16 15:52:00.000', '2026-07-16 15:52:00.228'),
       ('0190f6c4-6200-7000-8000-000000000918', '/api/v1/config-groups', 'POST', 400, 0, 241, '192.168.1.8', 3, '2026-07-17 16:59:00.000', '2026-07-17 16:59:00.241'),
       ('0190f6c4-6200-7000-8000-000000000919', '/api/v1/system/users', 'PUT', 200, 1, 254, '127.0.0.1', 1, '2026-07-18 08:06:00.000', '2026-07-18 08:06:00.254'),
       ('0190f6c4-6200-7000-8000-000000000920', '/api/v1/monitor/online', 'DELETE', 200, 1, 267, '192.168.1.8', 2, '2026-07-19 09:13:00.000', '2026-07-19 09:13:00.267'),
       ('0190f6c4-6200-7000-8000-000000000921', '/api/v1/files', 'GET', 200, 1, 280, '127.0.0.1', 3, '2026-07-20 10:20:00.000', '2026-07-20 10:20:00.280'),
       ('0190f6c4-6200-7000-8000-000000000922', '/api/v1/notices', 'POST', 200, 1, 293, '192.168.1.8', 1, '2026-07-14 11:27:00.000', '2026-07-14 11:27:00.293'),
       ('0190f6c4-6200-7000-8000-000000000923', '/api/v1/auth/login', 'PUT', 200, 1, 46, '127.0.0.1', 2, '2026-07-15 12:34:00.000', '2026-07-15 12:34:00.046'),
       ('0190f6c4-6200-7000-8000-000000000924', '/api/v1/config-groups', 'DELETE', 200, 1, 59, '192.168.1.8', 3, '2026-07-16 13:41:00.000', '2026-07-16 13:41:00.059'),
       ('0190f6c4-6200-7000-8000-000000000925', '/api/v1/system/users', 'GET', 200, 1, 72, '127.0.0.1', 1, '2026-07-17 14:48:00.000', '2026-07-17 14:48:00.072'),
       ('0190f6c4-6200-7000-8000-000000000926', '/api/v1/monitor/online', 'POST', 200, 1, 85, '192.168.1.8', 2, '2026-07-18 15:55:00.000', '2026-07-18 15:55:00.085'),
       ('0190f6c4-6200-7000-8000-000000000927', '/api/v1/files', 'PUT', 500, 0, 98, '127.0.0.1', 3, '2026-07-19 16:02:00.000', '2026-07-19 16:02:00.098'),
       ('0190f6c4-6200-7000-8000-000000000928', '/api/v1/notices', 'DELETE', 200, 1, 111, '192.168.1.8', 1, '2026-07-20 08:09:00.000', '2026-07-20 08:09:00.111'),
       ('0190f6c4-6200-7000-8000-000000000929', '/api/v1/auth/login', 'GET', 200, 1, 124, '127.0.0.1', 2, '2026-07-14 09:16:00.000', '2026-07-14 09:16:00.124'),
       ('0190f6c4-6200-7000-8000-000000000930', '/api/v1/config-groups', 'POST', 200, 1, 137, '192.168.1.8', 3, '2026-07-15 10:23:00.000', '2026-07-15 10:23:00.137'),
       ('0190f6c4-6200-7000-8000-000000000931', '/api/v1/system/users', 'PUT', 200, 1, 150, '127.0.0.1', 1, '2026-07-16 11:30:00.000', '2026-07-16 11:30:00.150'),
       ('0190f6c4-6200-7000-8000-000000000932', '/api/v1/monitor/online', 'DELETE', 200, 1, 163, '192.168.1.8', 2, '2026-07-17 12:37:00.000', '2026-07-17 12:37:00.163'),
       ('0190f6c4-6200-7000-8000-000000000933', '/api/v1/files', 'GET', 200, 1, 176, '127.0.0.1', 3, '2026-07-18 13:44:00.000', '2026-07-18 13:44:00.176'),
       ('0190f6c4-6200-7000-8000-000000000934', '/api/v1/notices', 'POST', 200, 1, 189, '192.168.1.8', 1, '2026-07-19 14:51:00.000', '2026-07-19 14:51:00.189'),
       ('0190f6c4-6200-7000-8000-000000000935', '/api/v1/auth/login', 'PUT', 200, 1, 202, '127.0.0.1', 2, '2026-07-20 15:58:00.000', '2026-07-20 15:58:00.202'),
       ('0190f6c4-6200-7000-8000-000000000936', '/api/v1/config-groups', 'DELETE', 400, 0, 215, '192.168.1.8', 3, '2026-07-14 16:05:00.000', '2026-07-14 16:05:00.215');
