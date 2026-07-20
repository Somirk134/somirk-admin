-- 配置分组、短信日志、文件存储配置、文件分组、文件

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
    id           CHAR(36)     NOT NULL PRIMARY KEY,
    name         VARCHAR(256) NOT NULL,
    url          VARCHAR(1024) NOT NULL,
    size         BIGINT       NOT NULL DEFAULT 0,
    storage_type VARCHAR(32)  NOT NULL DEFAULT 'local',
    group_id     VARCHAR(64)  NULL,
    mime_type    VARCHAR(128) NULL,
    created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY idx_file_group (group_id),
    KEY idx_file_name (name),
    CONSTRAINT fk_file_group FOREIGN KEY (group_id) REFERENCES sys_file_group (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 权限
INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000411', 'system:settings:view', '系统配置查看', 'API'),
       ('0190f6c4-6200-7000-8000-000000000412', 'system:settings:edit', '系统配置编辑', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000413', 'system:fileconfig:list', '文件存储配置列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000414', 'system:fileconfig:edit', '文件存储配置编辑', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000415', 'system:file:list', '文件列表', 'API'),
       ('0190f6c4-6200-7000-8000-000000000416', 'system:file:upload', '文件上传', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000417', 'system:file:delete', '文件删除', 'ACTION');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id
FROM sys_permission
WHERE id IN (
             '0190f6c4-6200-7000-8000-000000000411',
             '0190f6c4-6200-7000-8000-000000000412',
             '0190f6c4-6200-7000-8000-000000000413',
             '0190f6c4-6200-7000-8000-000000000414',
             '0190f6c4-6200-7000-8000-000000000415',
             '0190f6c4-6200-7000-8000-000000000416',
             '0190f6c4-6200-7000-8000-000000000417'
    );

-- 导航：系统配置 + 文件管理
INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES ('system-settings', 'system', '系统配置', '/system/settings', 'OptionsOutline', 'system:settings:view', 'ROUTE', 155, 1),
       ('file', NULL, '文件管理', NULL, 'FolderOpenOutline', NULL, 'DIR', 200, 1),
       ('file-list', 'file', '文件列表', '/file/list', 'DocumentsOutline', 'system:file:list', 'ROUTE', 210, 1);

-- 配置分组种子（与前端 mock defaultConfigGroups 对齐）
INSERT IGNORE INTO sys_config_group (group_code, group_name, config_value)
VALUES ('system', '系统配置',
        '{"siteName":"Somirk Admin","siteDescription":"个人开发者后台脚手架","siteLogo":"","copyright":"© Somirk","icp":"","watermarkEnabled":false,"watermarkType":"username","watermarkCustomText":"","watermarkOpacity":0.1}'),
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
        '{"provider":"local","domain":"http://localhost:5173","localPath":"./uploads","maxSize":10,"allowTypes":"jpg,png,pdf","minioEndpoint":"","minioAccessKey":"","minioSecretKey":"","minioBucket":"","aliyunEndpoint":"","aliyunAccessKey":"","aliyunSecretKey":"","aliyunBucket":"","tencentSecretId":"","tencentSecretKey":"","tencentBucket":"","tencentRegion":"","rustfsEndpoint":"","rustfsAccessKey":"","rustfsSecretKey":"","rustfsBucket":""}'),
       ('push', '推送配置',
        '{"dingtalk":{"signName":"","tokenId":""},"feishu":{"signName":"","tokenId":""},"wechat_work":{"signName":"","tokenId":""}}'),
       ('thirdParty', '第三方登录',
        '{"wechat":{"enabled":false,"appId":"","appSecret":""},"alipay":{"enabled":false,"appId":"","privateKey":"","publicKey":""},"github":{"enabled":false,"clientId":"","clientSecret":""}}'),
       ('payment', '支付配置',
        '{"wechatPay":{"enabled":false,"mchId":"","appId":"","apiV3Key":"","privateKey":"","certSerialNo":"","notifyUrl":""},"alipay":{"enabled":false,"appId":"","privateKey":"","publicKey":"","signType":"RSA2","gatewayUrl":"https://openapi.alipay.com/gateway.do","notifyUrl":""}}'),
       ('security', '安全配置',
        '{"encryptEnabled":false,"encryptScope":"partial","encryptPublicKey":"","encryptPrivateKey":"","disableDevtool":false,"tokenName":"Authorization","tokenTimeout":86400,"tokenActiveTimeout":86400,"tokenIsConcurrent":true,"tokenIsShare":true,"tokenStyle":"uuid","tokenIsLog":false,"tokenIsReadHeader":true,"tokenIsPrint":true,"sessionTimeout":86400,"concurrentLogin":true}');

-- 文件存储配置种子
INSERT IGNORE INTO sys_file_config (id, name, storage_type, is_master, endpoint, bucket, access_key, secret_key, region, domain, remark)
VALUES ('0190f6c4-6200-7000-8000-000000000701', '本地默认', 'local', 1, '', 'uploads', '', '', '', '', '开发环境默认'),
       ('0190f6c4-6200-7000-8000-000000000702', 'MinIO 测试', 'minio', 0, 'http://localhost:9000', 'somirk', 'minioadmin', '******', '', '', '');

-- 文件分组种子
INSERT IGNORE INTO sys_file_group (id, name)
VALUES ('image', '图片'),
       ('doc', '文档'),
       ('fg-test', '测试分组');

-- 样例文件
INSERT IGNORE INTO sys_file (id, name, url, size, storage_type, group_id, mime_type, created_at)
VALUES ('0190f6c4-6200-7000-8000-000000000801', 'logo.png', 'https://picsum.photos/seed/somirk/320', 20480, 'local', 'image', 'image/png', '2026-07-20 08:00:00.000'),
       ('0190f6c4-6200-7000-8000-000000000802', 'banner.jpg', 'https://picsum.photos/seed/banner/320', 35840, 'local', 'image', 'image/jpeg', '2026-07-20 08:10:00.000'),
       ('0190f6c4-6200-7000-8000-000000000803', 'readme.md', '#', 4096, 'local', 'doc', 'text/markdown', '2026-07-20 08:20:00.000'),
       ('0190f6c4-6200-7000-8000-000000000804', 'draft.txt', '#', 1024, 'local', NULL, 'text/plain', '2026-07-20 08:30:00.000'),
       ('0190f6c4-6200-7000-8000-000000000805', 'default_avatar.jpg', 'https://picsum.photos/seed/avatar/320', 18432, 'local', 'fg-test', 'image/jpeg', '2026-07-20 08:40:00.000'),
       ('0190f6c4-6200-7000-8000-000000000806', 'cover.png', 'https://picsum.photos/seed/cover/320', 28672, 'local', 'fg-test', 'image/png', '2026-07-20 08:45:00.000'),
       ('0190f6c4-6200-7000-8000-000000000807', 'intro.mp4', '#', 1048576, 'local', 'fg-test', 'video/mp4', '2026-07-20 08:50:00.000'),
       ('0190f6c4-6200-7000-8000-000000000808', 'notes.txt', '#', 2048, 'local', NULL, 'text/plain', '2026-07-20 09:00:00.000'),
       ('0190f6c4-6200-7000-8000-000000000809', 'photo-01.jpg', 'https://picsum.photos/seed/photo1/320', 24576, 'local', NULL, 'image/jpeg', '2026-07-20 09:05:00.000'),
       ('0190f6c4-6200-7000-8000-000000000810', 'photo-02.jpg', 'https://picsum.photos/seed/photo2/320', 22528, 'local', NULL, 'image/jpeg', '2026-07-20 09:10:00.000');
