# Somirk Admin 路线图

对标：[mars-admin](https://gitee.com/Marsfactory/mars-admin)  
原则：单应用企业后台，**不做**多租户 SaaS、PF4J 插件平台、OAuth2 授权服务器。

---

## 阶段总览

| 阶段 | 主题 | 状态 |
|------|------|------|
| A | 用户 / 角色 / 菜单 / 部门 | ✅ 已完成 |
| B | 动态路由 + RBAC + 布局 | ✅ 已完成 |
| C | 字典 + 参数配置 | ✅ 已完成 |
| D | 操作日志 + 登录日志 | ✅ 已完成 |
| E | 代码清理 + 开发文档 | ✅ 已完成 |
| F | 控制台增强 + 个人中心 | ✅ 当前 |
| G | 岗位 + 数据权限 | 🔲 待做 |
| H | 系统监控 | 🔲 待做 |
| I | 定时任务（Quartz） | 🔲 待做 |
| J | 文件管理 | 🔲 待做 |
| K | 代码生成器 | 🔲 待做 |
| L | 消息中心 / 公告 | 🔲 待做 |

---

## 已完成能力（阶段 A–D）

- [x] Session 登录 / 登出 / CSRF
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

**目标**：接近 mars-admin 首页体验。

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
| 角色数据范围 | mars `dataScope`：全部 / 本部门 / 本部门及以下 / 仅本人 / 自定义 |
| SQL 过滤 | 列表接口按数据权限拼接 dept 条件 |

**参考 mars-admin**：`SysRole.dataScope`、`@DataScope` 注解模式。

---

## 阶段 H：系统监控

| 任务 | 说明 |
|------|------|
| 在线用户 | Redis Session 扫描 + 强退 |
| 服务监控 | CPU、内存、JVM、磁盘（Spring Actuator 已有基础） |
| 缓存监控 | Redis key 统计 |
| API 访问日志 | 可选：独立于 oper_log 的 access log |

---

## 阶段 I：定时任务

| 任务 | 说明 |
|------|------|
| Quartz 集成 | 任务 CRUD、启停、执行一次 |
| 执行日志 | 成功/失败记录 |
| 管理页 | `JobView.vue` |

---

## 阶段 J：文件管理

| 任务 | 说明 |
|------|------|
| MinIO 存储 | `deploy/compose.yml` 已预留 MinIO |
| 文件上传 / 列表 / 删除 | 对接 `sys_file` 表 |
| 存储配置 | 本地 / MinIO 切换 |

---

## 阶段 K：代码生成器

| 任务 | 说明 |
|------|------|
| 表元数据读取 | information_schema |
| 模板引擎 | Velocity / Freemarker |
| 生成 | Entity、Mapper、Service、Controller、Vue 页面 |

---

## 阶段 L：消息与认证增强

| 任务 | 说明 |
|------|------|
| 通知公告 | `sys_notice` |
| 验证码 | 图形验证码登录 |
| 注册 / 多种登录 | 按业务需要选型 |

**明确不做（除非需求变更）**：

- PF4J 插件运行时
- 多租户 `tenant_id` 全链路
- Spring Authorization Server / OAuth2 AS
- UniApp 移动端（可另开仓库）

---

## 技术债与优化（随时可做）

- [ ] 接入 springdoc OpenAPI（README 曾提及，当前未引入依赖）
- [ ] 用户列表分页与统一分页响应
- [ ] 菜单管理树形拖拽排序
- [ ] 单元测试覆盖 SystemAdminService
- [ ] E2E：Playwright 登录 + 系统管理冒烟

---

## 迭代约定

1. 每完成一个阶段：更新本文件状态列，并在 `DEVELOPMENT.md` 补充新 API 说明（如有）。
2. 数据库只增 Flyway 版本，不改编已发布迁移。
3. 新菜单必须同时：SQL 种子 + `dynamic.ts` + 权限码 + 后端 `@PreAuthorize`。
4. 合并到 `master`，保持工作区无无关代码。

---

*最后更新：阶段 F（控制台增强 + 个人中心）*
