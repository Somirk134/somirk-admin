# Somirk Admin

开箱即用的企业后台管理脚手架，参考 [mars-admin](https://gitee.com/Marsfactory/mars-admin) 能力模型：**用户 / 角色 / 菜单 / 部门** CRUD、动态菜单路由、按钮级权限。基于 Spring Boot + Vue 3 + Naive UI，并保留可选 PF4J 插件扩展能力。

## 功能概览

| 模块 | 说明 |
|------|------|
| 身份认证 | Session + CSRF，数据库用户仓储 |
| 系统管理 | 用户、角色、菜单、部门、字典、参数配置 CRUD（`/api/v1/system/*`） |
| 动态导航 | `sys_navigation` 驱动侧边栏与前端路由 |
| 权限控制 | RBAC + `@PreAuthorize` + 前端 `can()` |
| 插件中心 | PF4J 插件安装/启停（可选扩展） |

## 目录

- `platform-backend` — Spring Boot 4.1 后端
- `platform-web` — Vue 3 + Naive UI 管理端
- `platform-mobile` — UniApp 移动端骨架
- `platform-contracts` — OpenAPI 与插件契约
- `plugins/demo-plugin` — 示例插件
- `sql/somirk-system.sql` — 完整初始化脚本（与 Flyway V1 同步，供查阅/手动执行）
- `deploy` — PostgreSQL、Redis、MinIO

## 数据库

**不需要手动执行多个脚本。** 项目使用 Flyway，启动后端时自动执行：

| 文件 | 说明 |
|------|------|
| `db/migration/V1__somirk_init.sql` | 唯一迁移：建表 + 索引 + 种子数据（一次到位） |
| `db/migration/V2__oper_login_log.sql` | 操作日志、登录日志表与菜单 |

后续 schema 变更会新增 `V2`、`V3`…，**不要**重复执行旧版 V1~V7 分段脚本。

若本地已有旧版 V1~V7 迁移记录，请重建数据库：

```bash
docker compose -f deploy/compose.yml down -v
docker compose -f deploy/compose.yml up -d
```

演示账号：`admin / Somirk@2026`

## 本地启动

要求 JDK 25、Maven 3.9+、Node.js 24+、pnpm 11+、Docker Desktop。

```bash
docker compose -f deploy/compose.yml up -d
mvn clean package
java -jar platform-backend/platform-boot/target/platform-boot-0.1.0-SNAPSHOT.jar
```

```bash
cd platform-web
pnpm install
pnpm dev
```

- Web：`http://localhost:5173`
- 演示账号：`admin / Somirk@2026`
- OpenAPI：`http://localhost:8080/swagger-ui.html`

## 系统管理 API

| 资源 | 路径 |
|------|------|
| 用户 | `GET/POST /api/v1/system/users`，`PUT/DELETE /api/v1/system/users/{id}` |
| 角色 | `GET/POST /api/v1/system/roles`，`PUT/DELETE /api/v1/system/roles/{id}` |
| 菜单 | `GET/POST /api/v1/system/menus`，`DELETE /api/v1/system/menus/{id}` |
| 部门 | `GET/POST /api/v1/system/depts`，`PUT/DELETE /api/v1/system/depts/{id}` |
| 字典 | `GET/POST /api/v1/system/dict/types`，`GET /api/v1/system/dict/data/{typeCode}` |
| 参数 | `GET/POST /api/v1/system/configs`，`GET /api/v1/system/configs/value/{key}` |
| 操作日志 | `GET /api/v1/system/oper-logs` |
| 登录日志 | `GET /api/v1/system/login-logs` |

菜单变更后前端会重新加载导航树；新增路由页面需在 `platform-web/src/router/dynamic.ts` 的 `knownViews` 中注册组件映射。
