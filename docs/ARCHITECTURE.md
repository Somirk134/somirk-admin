# Somirk Admin 架构说明

> 定位：对齐 [mars-admin](https://gitee.com/Marsfactory/mars-admin) 的**单应用企业后台**，非多租户 SaaS、非插件平台。

## 1. 仓库结构

```
Somirk-Admin/
├── platform-backend/          # Java 后端（Maven 多模块）
│   ├── platform-shared/       # 公共类型、工具
│   ├── platform-core/         # 业务：身份、权限、导航、系统管理
│   └── platform-boot/         # 启动模块 + Flyway 迁移
├── platform-web/              # Vue 3 管理端
├── sql/somirk-system.sql      # 与 Flyway V1 一致的完整脚本（查阅/手动初始化）
├── deploy/compose.yml         # PostgreSQL + Redis + MinIO（MinIO 预留给后续文件模块）
└── docs/                      # 开发文档（本目录）
```

**已移除、不在范围内：** PF4J 插件、多租户、OAuth2 AS、移动端骨架、platform-contracts。

## 2. 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 4.1、Spring Security（Session + CSRF）、MyBatis-Flex、Flyway |
| 会话 | Spring Session Redis |
| 数据库 | PostgreSQL 18 |
| 前端 | Vue 3、Vite、Naive UI、Pinia、Vue Router |
| JDK | 25 |

与 mars-admin 的差异（有意保留）：

- 认证：Session Cookie，而非 Sa-Token
- ID：UUID，而非雪花/long
- ORM：MyBatis-Flex，而非 MyBatis-Plus

## 3. 后端模块职责

### platform-shared

跨模块 DTO、枚举、通用异常等，无 Spring Web 依赖。

### platform-core

| 包 | 职责 |
|----|------|
| `identity` | 用户实体、`UserDetailsService`、登录成功/失败处理 |
| `authorization` | 权限解析、`PermissionChecker`、`@PreAuthorize` 支持 |
| `navigation` | `sys_navigation` 读取、树构建、按权限过滤 |
| `session` | `/api/v1/session` 当前用户与会话 |
| `system` | 用户/角色/菜单/部门/字典/参数/日志 CRUD 与 AOP 操作日志 |

### platform-boot

- `SomirkPlatformApplication` 入口
- `application.yml` 数据源、Redis、Flyway
- `db/migration/V1__somirk_init.sql` 唯一迁移（建表 + 种子数据）

## 4. 数据库核心表

| 表 | 说明 |
|----|------|
| `sys_user` / `sys_role` / `sys_user_role` | 用户与角色 |
| `sys_permission` / `sys_role_permission` | 权限码（API / ACTION / MENU） |
| `sys_dept` | 部门树 |
| `sys_navigation` | 动态菜单（驱动侧边栏与前端路由） |
| `sys_dict_type` / `sys_dict_data` | 字典 |
| `sys_config` | 系统参数 |
| `sys_oper_log` / `sys_login_log` | 操作日志、登录日志 |

权限命名约定：`system:{资源}:{动作}`，例如 `system:user:add`。控制台：`dashboard:view`。

## 5. API 约定

- 前缀：`/api/v1/`
- 系统管理：`/api/v1/system/*`（见 `SystemAdminController`）
- 会话：`GET /api/v1/session`、`POST /api/v1/auth/login`、`POST /api/v1/auth/logout`
- 导航：`GET /api/v1/navigation`（按当前用户权限过滤）

响应格式由 `platform-shared` 中统一包装（如 `ApiResponse`）。

## 6. 前端架构

```
platform-web/src/
├── api/           # HTTP 客户端与 system API
├── layouts/       # PlatformLayout（侧边栏 + 顶栏）
├── router/        # 静态路由 + dynamic.ts 动态路由注册
├── stores/        # session、navigation、permission
└── views/
    ├── DashboardView.vue
    ├── LoginView.vue
    └── system/    # 各管理页面
```

**动态路由流程：**

1. 登录后请求 `/api/v1/navigation`
2. `buildChildRoutes()` 将菜单转为 Vue Router 子路由
3. 新页面必须在 `router/dynamic.ts` 的 `knownViews` 中映射 `path → 组件`
4. 路由 `meta.permission` 与 `stores/permission.ts` 的 `can()` 做守卫

## 7. 权限链路

```
sys_user → sys_user_role → sys_role → sys_role_permission → sys_permission.code
                                                                    ↓
登录后写入 Session → PermissionResolver → 导航过滤 + @PreAuthorize + 前端 can()
```

## 8. 日志

- **操作日志**：`OperLogAspect` 切面 `SystemAdminController` 的写操作
- **登录日志**：`AuthenticationSuccessHandler` / `AuthenticationFailureHandler`

## 9. 扩展新功能的标准路径

1. Flyway 新增 `V2__xxx.sql`（不要改已发布的 V1 checksum）
2. 后端：entity → mapper → service → controller，权限码写入 `sys_permission`
3. 种子或管理界面：在 `sys_navigation` 增加菜单
4. 前端：`views/` 新页面 + `api/system.ts` + `dynamic.ts` 注册
5. 按钮：`v-if="permission.can('system:xxx:add')"` 等

详细步骤见 [DEVELOPMENT.md](./DEVELOPMENT.md)，功能排期见 [ROADMAP.md](./ROADMAP.md)。
