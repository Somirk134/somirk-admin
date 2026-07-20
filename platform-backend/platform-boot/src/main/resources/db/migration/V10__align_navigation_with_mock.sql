-- 将侧边栏导航对齐前端 mock（platform-web/src/mocks/seed.ts navigationTree）
-- 不改前端样式，只修正后端菜单数据与路径

SET FOREIGN_KEY_CHECKS = 0;
DELETE FROM sys_navigation;
SET FOREIGN_KEY_CHECKS = 1;

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES
-- 首页
('nav-dashboard', NULL, '首页', '/', 'HomeOutline', NULL, 'ROUTE', 1, 1),

-- 系统管理
('nav-system', NULL, '系统管理', NULL, 'SettingsOutline', NULL, 'DIR', 10, 1),
('nav-user', 'nav-system', '用户管理', '/system/user', 'PersonOutline', 'system:user:list', 'ROUTE', 11, 1),
('nav-role', 'nav-system', '角色管理', '/system/role', 'PeopleOutline', 'system:role:list', 'ROUTE', 12, 1),
('nav-menu', 'nav-system', '菜单管理', '/system/menu', 'MenuOutline', 'system:menu:list', 'ROUTE', 13, 1),
('nav-dict', 'nav-system', '字典管理', '/system/dict', 'BookOutline', 'system:dict:list', 'ROUTE', 14, 1),
('nav-settings', 'nav-system', '系统配置', '/system/settings', 'OptionsOutline', 'system:settings:view', 'ROUTE', 15, 1),

-- 系统日志
('nav-log', NULL, '系统日志', NULL, 'DocumentTextOutline', NULL, 'DIR', 20, 1),
('nav-oper-log', 'nav-log', '操作日志', '/log/operlog', 'ListOutline', 'system:operlog:list', 'ROUTE', 21, 1),
('nav-login-log', 'nav-log', '登录日志', '/log/loginlog', 'LogInOutline', 'system:loginlog:list', 'ROUTE', 22, 1),

-- 系统监控
('nav-monitor', NULL, '系统监控', NULL, 'PulseOutline', NULL, 'DIR', 30, 1),
('nav-online', 'nav-monitor', '在线用户', '/monitor/online', 'PeopleCircleOutline', 'monitor:online:list', 'ROUTE', 31, 1),
('nav-job', 'nav-monitor', '定时任务', '/monitor/job', 'TimerOutline', 'monitor:job:list', 'ROUTE', 32, 1),
('nav-cache', 'nav-monitor', '缓存监控', '/monitor/cache', 'LayersOutline', 'monitor:cache:view', 'ROUTE', 33, 1),
('nav-server', 'nav-monitor', '服务监控', '/monitor/server', 'HardwareChipOutline', 'monitor:server:view', 'ROUTE', 34, 1),
('nav-api', 'nav-monitor', 'API访问统计', '/monitor/api-access', 'AnalyticsOutline', 'monitor:api:view', 'ROUTE', 35, 1),

-- 文件管理
('nav-file', NULL, '文件管理', NULL, 'FolderOpenOutline', NULL, 'DIR', 40, 1),
('nav-file-list', 'nav-file', '文件列表', '/file/list', 'DocumentsOutline', 'system:file:list', 'ROUTE', 41, 1),

-- 消息中心
('nav-message', NULL, '消息中心', NULL, 'NotificationsOutline', NULL, 'DIR', 50, 1),
('nav-notice', 'nav-message', '系统通知', '/message/notice', 'MegaphoneOutline', 'message:notice:list', 'ROUTE', 51, 1),
('nav-chat', 'nav-message', '即时聊天', '/message/chat', 'ChatbubbleOutline', 'message:chat:view', 'ROUTE', 52, 1),

-- 开发工具
('nav-dev', NULL, '开发工具', NULL, 'HammerOutline', NULL, 'DIR', 90, 1),
('nav-codegen', 'nav-dev', '代码生成', '/tool/gen', 'CodeSlashOutline', 'dev:codegen:view', 'ROUTE', 91, 1);
