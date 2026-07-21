package com.somirk.platform.core.navigation.config;

import com.somirk.platform.core.authorization.service.PermissionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * 启动时对齐：
 * 1) sys_navigation ↔ 前端 mock navigationTree
 * 2) 菜单所需权限写入 sys_permission，并授予 admin
 * <p>
 * 解决：菜单在库里有，但因 admin 缺权限被 NavigationPermissionFilter 滤掉。
 */
@Component
@Order(50)
public class NavigationMockAlignRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(NavigationMockAlignRunner.class);
    private static final String ADMIN_ROLE_ID = "0190f6c4-6200-7000-8000-000000000401";
    private static final UUID ADMIN_USER_ID = UUID.fromString("0190f6c4-6200-7000-8000-000000000101");

    private static final List<Perm> MENU_PERMISSIONS = List.of(
            p("0190f6c4-6200-7000-8000-000000000411", "system:settings:view", "系统配置查看", "API"),
            p("0190f6c4-6200-7000-8000-000000000412", "system:settings:edit", "系统配置编辑", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000413", "system:fileconfig:list", "文件存储配置列表", "API"),
            p("0190f6c4-6200-7000-8000-000000000414", "system:fileconfig:edit", "文件存储配置编辑", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000415", "system:file:list", "文件列表", "API"),
            p("0190f6c4-6200-7000-8000-000000000416", "system:file:upload", "文件上传", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000417", "system:file:delete", "文件删除", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000387", "monitor:online:list", "在线用户列表", "API"),
            p("0190f6c4-6200-7000-8000-000000000388", "monitor:online:kick", "强制下线", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000421", "monitor:job:list", "定时任务列表", "API"),
            p("0190f6c4-6200-7000-8000-000000000422", "monitor:job:add", "新增定时任务", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000423", "monitor:job:edit", "编辑定时任务", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000424", "monitor:job:delete", "删除定时任务", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000425", "monitor:job:run", "执行定时任务", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000426", "monitor:cache:view", "缓存监控", "API"),
            p("0190f6c4-6200-7000-8000-000000000427", "monitor:server:view", "服务监控", "API"),
            p("0190f6c4-6200-7000-8000-000000000428", "monitor:api:view", "API访问统计", "API"),
            p("0190f6c4-6200-7000-8000-000000000441", "monitor:server-manager:list", "服务器管理列表", "API"),
            p("0190f6c4-6200-7000-8000-000000000442", "monitor:server-manager:add", "新增服务器", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000443", "monitor:server-manager:edit", "编辑服务器", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000444", "monitor:server-manager:delete", "删除服务器", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000445", "monitor:server-manager:test", "测试服务器连接", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000446", "monitor:server-manager:connect", "SSH终端连接", "ACTION"),
            p("0190f6c4-6200-7000-8000-000000000447", "monitor:druid:list", "SQL监控", "API")
    );

    private final JdbcTemplate jdbcTemplate;
    private final PermissionService permissionService;

    public NavigationMockAlignRunner(JdbcTemplate jdbcTemplate, PermissionService permissionService) {
        this.jdbcTemplate = jdbcTemplate;
        this.permissionService = permissionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            alignRoleBuiltInFlags();
            ensureMenuPermissions();
            syncNavigation();
            grantAllPermissionsToAdmin();
            permissionService.invalidate(ADMIN_USER_ID);
            log.debug("导航/权限已对齐 mock（菜单 {} 条，admin 权限 {} 条）",
                    jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sys_navigation", Integer.class),
                    jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM sys_role_permission WHERE role_id = ?",
                            Integer.class,
                            ADMIN_ROLE_ID));
        } catch (Exception ex) {
            log.warn("导航/权限对齐跳过：{}", ex.getMessage());
        }
    }

    /** mock：仅 admin 为内置；普通用户角色可删除。 */
    private void alignRoleBuiltInFlags() {
        jdbcTemplate.update("UPDATE sys_role SET built_in = 1 WHERE code = 'admin'");
        jdbcTemplate.update("UPDATE sys_role SET built_in = 0 WHERE code = 'user'");
    }

    private void ensureMenuPermissions() {
        for (var perm : MENU_PERMISSIONS) {
            Integer exists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_permission WHERE code = ?", Integer.class, perm.code());
            if (exists != null && exists > 0) {
                continue;
            }
            jdbcTemplate.update(
                    "INSERT INTO sys_permission (id, code, name, type) VALUES (?, ?, ?, ?)",
                    perm.id(), perm.code(), perm.name(), perm.type());
        }
    }

    private void grantAllPermissionsToAdmin() {
        jdbcTemplate.update(
                """
                INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
                SELECT ?, id FROM sys_permission
                """,
                ADMIN_ROLE_ID);
    }

    private void syncNavigation() {
        ensureMonitorExtraMenus();

        Integer monitor = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_navigation WHERE id = 'nav-monitor'", Integer.class);
        Integer file = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_navigation WHERE id = 'nav-file'", Integer.class);
        Integer settings = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_navigation WHERE id = 'nav-settings'", Integer.class);
        if (monitor != null && monitor > 0 && file != null && file > 0 && settings != null && settings > 0) {
            log.debug("导航已包含监控/文件/系统配置，跳过菜单重建");
            return;
        }

        log.warn("导航缺少监控/文件/系统配置，开始按 mock 重建");
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
        jdbcTemplate.update("DELETE FROM sys_navigation");
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");

        insert("nav-dashboard", null, "首页", "/", "HomeOutline", null, "ROUTE", 1);

        insert("nav-system", null, "系统管理", null, "SettingsOutline", null, "DIR", 10);
        insert("nav-user", "nav-system", "用户管理", "/system/user", "PersonOutline", "system:user:list", "ROUTE", 11);
        insert("nav-role", "nav-system", "角色管理", "/system/role", "PeopleOutline", "system:role:list", "ROUTE", 12);
        insert("nav-menu", "nav-system", "菜单管理", "/system/menu", "MenuOutline", "system:menu:list", "ROUTE", 13);
        insert("nav-dict", "nav-system", "字典管理", "/system/dict", "BookOutline", "system:dict:list", "ROUTE", 14);
        insert("nav-settings", "nav-system", "系统配置", "/system/settings", "OptionsOutline", "system:settings:view", "ROUTE", 15);

        insert("nav-log", null, "系统日志", null, "DocumentTextOutline", null, "DIR", 20);
        insert("nav-oper-log", "nav-log", "操作日志", "/log/operlog", "ListOutline", "system:operlog:list", "ROUTE", 21);
        insert("nav-login-log", "nav-log", "登录日志", "/log/loginlog", "LogInOutline", "system:loginlog:list", "ROUTE", 22);

        insert("nav-monitor", null, "系统监控", null, "PulseOutline", null, "DIR", 30);
        insert("nav-online", "nav-monitor", "在线用户", "/monitor/online", "PeopleCircleOutline", "monitor:online:list", "ROUTE", 31);
        insert("nav-job", "nav-monitor", "定时任务", "/monitor/job", "TimerOutline", "monitor:job:list", "ROUTE", 32);
        insert("nav-cache", "nav-monitor", "缓存监控", "/monitor/cache", "LayersOutline", "monitor:cache:view", "ROUTE", 33);
        insert("nav-server", "nav-monitor", "服务监控", "/monitor/server", "HardwareChipOutline", "monitor:server:view", "ROUTE", 34);
        insert("nav-api", "nav-monitor", "API访问统计", "/monitor/api-access", "AnalyticsOutline", "monitor:api:view", "ROUTE", 35);
        insert("nav-server-manager", "nav-monitor", "服务器管理", "/monitor/server-manager", "ServerOutline", "monitor:server-manager:list", "ROUTE", 36);
        insert("nav-druid", "nav-monitor", "SQL监控", "/monitor/druid", "PieChartOutline", "monitor:druid:list", "ROUTE", 37);

        insert("nav-file", null, "文件管理", null, "FolderOpenOutline", null, "DIR", 40);
        insert("nav-file-list", "nav-file", "文件列表", "/file/list", "DocumentsOutline", "system:file:list", "ROUTE", 41);

        insert("nav-message", null, "消息中心", null, "NotificationsOutline", null, "DIR", 50);
        insert("nav-notice", "nav-message", "系统通知", "/message/notice", "MegaphoneOutline", "message:notice:list", "ROUTE", 51);
        insert("nav-chat", "nav-message", "即时聊天", "/message/chat", "ChatbubbleOutline", "message:chat:view", "ROUTE", 52);

        insert("nav-dev", null, "开发工具", null, "HammerOutline", null, "DIR", 90);
        insert("nav-codegen", "nav-dev", "代码生成", "/tool/gen", "CodeSlashOutline", "dev:codegen:view", "ROUTE", 91);
    }

    /** 已有导航树时，补齐并修正服务器管理 / SQL 监控（含图标）。 */
    private void ensureMonitorExtraMenus() {
        upsertNav(
                "nav-server-manager",
                "nav-monitor",
                "服务器管理",
                "/monitor/server-manager",
                "ServerOutline",
                "monitor:server-manager:list",
                "ROUTE",
                36);
        upsertNav(
                "nav-druid",
                "nav-monitor",
                "SQL监控",
                "/monitor/druid",
                "PieChartOutline",
                "monitor:druid:list",
                "ROUTE",
                37);
    }

    private void upsertNav(
            String id,
            String parentId,
            String name,
            String path,
            String icon,
            String permission,
            String type,
            int sort) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_navigation WHERE id = ?", Integer.class, id);
        if (exists != null && exists > 0) {
            jdbcTemplate.update(
                    """
                    UPDATE sys_navigation
                    SET parent_id = ?, name = ?, path = ?, icon = ?, permission = ?, type = ?, sort = ?, visible = 1
                    WHERE id = ?
                    """,
                    parentId, name, path, icon, permission, type, sort, id);
            return;
        }
        insert(id, parentId, name, path, icon, permission, type, sort);
    }

    private void insert(
            String id,
            String parentId,
            String name,
            String path,
            String icon,
            String permission,
            String type,
            int sort) {
        jdbcTemplate.update(
                """
                INSERT INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)
                """,
                id, parentId, name, path, icon, permission, type, sort);
    }

    private static Perm p(String id, String code, String name, String type) {
        return new Perm(id, code, name, type);
    }

    private record Perm(String id, String code, String name, String type) {
    }
}
