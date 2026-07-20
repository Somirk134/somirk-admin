-- 注册审核状态
INSERT IGNORE INTO sys_dict_data (id, type_code, label, value, sort)
VALUES ('0190f6c4-6200-7000-8000-000000000615', 'sys_user_status', '待审核', 'PENDING', 3);

-- 普通用户角色（注册用户默认角色）
INSERT IGNORE INTO sys_role (id, code, name, built_in)
VALUES ('0190f6c4-6200-7000-8000-000000000402', 'user', '普通用户', 1);

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES ('0190f6c4-6200-7000-8000-000000000402', '0190f6c4-6200-7000-8000-000000000201');

-- 认证配置（JSON）
INSERT IGNORE INTO sys_config (id, config_key, config_value, name, remark)
VALUES ('0190f6c4-6200-7000-8000-000000000631', 'auth.register',
        '{"enabled":true,"needAudit":true,"defaultRole":"user"}',
        '注册配置', '开放注册、审核策略、默认角色'),
       ('0190f6c4-6200-7000-8000-000000000632', 'auth.login',
        '{"captchaEnabled":false,"maxRetryCount":5,"lockTime":30,"rememberMe":true}',
        '登录配置', '验证码、重试锁定、记住我');
