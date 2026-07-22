# Somirk Admin 路线图

原则：单应用后台脚手架，面向个人开发者快速二开，**不做**多租户 SaaS、PF4J 插件平台、OAuth2 授权服务器。

---

## 阶段总览

| 阶段 | 主题 | 状态 |
|------|------|------|
| A | 用户 / 角色 / 菜单 / 部门 | ✅ 已完成 |
| B | 动态路由 + RBAC + 布局 | ✅ 已完成 |
| C | 字典 + 参数配置 | ✅ 已完成 |
| D | 操作日志 + 登录日志 | ✅ 已完成 |
| E | 代码清理 + 开发文档 | ✅ 已完成 |
| F | 控制台增强 + 个人中心 | ✅ 已完成 |
| G | 岗位 + 数据权限 | 🔲 待做 |
| H | 系统监控 | ✅ 已完成 |
| I | 定时任务（Quartz） | ✅ 已完成 |
| J | 文件管理 | ✅ 已完成 |
| K | 代码生成器 | ✅ 已完成 |
| L | 消息中心 / 公告 / 认证增强 | 🟡 部分完成 |

---

## 已完成能力（阶段 A–D）

- [x] Session 登录 / 登出（Sa-Token Header Token）
- [x] 用户 CRUD、角色分配、部门关联
- [x] 角色 CRUD、权限码勾选
- [x] 菜单 CRUD（`sys_navigation`）
- [x] 部门树 CRUD
- [x] 字典类型 / 字典数据
- [x] 系统参数 `sys_config`
- [x] 操作日志（AOP）、登录日志
- [x] 前端 Naive UI 管理页、侧边栏动态菜单
- [x] 路由权限守卫、按钮 `can()`
- [x] 控制台占位页 `DashboardView`
- [x] 控制台统计卡片与快捷入口（阶段 F）
- [x] 个人中心：资料、改密、主题设置（阶段 F）

---

## 阶段 F：控制台 + 个人中心

**目标**：完善控制台首页信息密度与常用入口。

| 任务 | 说明 | 状态 |
|------|------|------|
| Dashboard 统计卡片 | 用户数、今日登录、在线用户（接登录日志统计） | ✅ |
| 快捷入口 | 常用系统管理链接 | ✅ |
| 个人中心 | 修改资料、改密码、头像 URL | ✅ |
| 布局设置 | 主题、侧边栏折叠 | ✅ |

**涉及**：`DashboardView.vue`、`ProfileView.vue`、`/api/v1/dashboard/*`、`/api/v1/profile/*`

---

## 阶段 G：岗位 + 数据权限

| 任务 | 说明 |
|------|------|
| `sys_post` | 岗位 CRUD |
| 用户-岗位关联 | `sys_user_post` |
| 角色数据范围 | `dataScope`：全部 / 本部门 / 本部门及以下 / 仅本人 / 自定义 |
| SQL 过滤 | 列表接口按数据权限拼接 dept 条件 |

**实现参考**：`SysRole.dataScope` 字段 + `@DataScope` 注解式 SQL 过滤。

---

## 阶段 H：系统监控

| 任务 | 说明 | 状态 |
|------|------|------|
| 在线用户 | Session 扫描 + 强退 | ✅ |
| 服务监控 | CPU、内存、JVM、磁盘 | ✅ `ServerMonitorController` |
| 缓存监控 | Redis key 统计 | ✅ `CacheMonitorController` |
| API 访问日志 | 独立于 oper_log 的 access log | ✅ `ApiAccessMonitorController` + 异步落库 |
| 服务器管理 | SSH 终端 / 服务器资产 | ✅ `ServerManagerController` |

---

## 阶段 I：定时任务

| 任务 | 说明 | 状态 |
|------|------|------|
| Quartz 集成 | 任务 CRUD、启停、执行一次 | ✅ `JobMonitorController` |
| 执行日志 | 成功/失败记录 | ✅ |
| 管理页 | `JobView.vue` | ✅ |

---

## 阶段 J：文件管理

| 任务 | 说明 | 状态 |
|------|------|------|
| MinIO / S3 存储 | `deploy/compose.yml` 已预留 MinIO | ✅ |
| 文件上传 / 列表 / 删除 | 对接 `sys_file` 表 | ✅ `FileController` |
| 存储配置 | 本地 / MinIO / S3 切换 | ✅ `FileConfigController` |
| 文件分组 | 分组 CRUD | ✅ `FileGroupController` |

---

## 阶段 K：代码生成器

| 任务 | 说明 | 状态 |
|------|------|------|
| 表元数据读取 | information_schema | ✅ |
| 模板引擎 | Velocity 模板 | ✅ `CodegenTemplateService` |
| 生成 | Entity、Mapper、Service、Controller、Vue 页面 | ✅ `CodegenController` |

---

## 阶段 L：消息与认证增强

| 任务 | 说明 | 状态 |
|------|------|------|
| 通知公告 | `sys_notice` | ✅ `NoticeController` |
| 站内信 / 群聊 | WebSocket 消息 | ✅ `ChatController` |
| 验证码 | 图形验证码登录 | ✅ `CaptchaService` |
| OAuth 第三方登录 | GitHub / 微信 / 支付宝 | ✅ `OAuthController` |
| 注册 / 多种登录 | 按业务需要选型 | 🟡 注册配置已有，按需扩展 |

**明确不做（除非需求变更）**：

- PF4J 插件运行时
- 多租户 `tenant_id` 全链路
- Spring Authorization Server / OAuth2 AS
- UniApp 移动端（可另开仓库）

---

## 技术债与优化（随时可做）

- [x] 接入 springdoc OpenAPI（`/swagger-ui.html`，`SPRINGDOC_ENABLED=false` 可关闭）
- [x] 用户列表分页与统一分页响应（`PageResult`）
- [x] 全局异常与 API 响应统一（`ApiResponse` / `ProblemDetail` / `ApiExceptions`）
- [ ] 菜单管理树形拖拽排序
- [x] 单元测试覆盖 `SystemAdminService` 核心业务规则
- [ ] E2E：Playwright 登录 + 系统管理冒烟

---

## 迭代约定

1. 每完成一个阶段：更新本文件状态列，并在 `DEVELOPMENT.md` 补充新 API 说明（如有）。
2. 数据库只增 Flyway 版本，不改编已发布迁移。
3. 新菜单必须同时：SQL 种子 + `dynamic.ts` + 权限码 + 后端 `@PreAuthorize`。
4. 合并到 `master`，保持工作区无无关代码。

---

*最后更新：springdoc OpenAPI + SystemAdminService 单测*
