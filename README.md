# Somirk Admin

开箱即用的企业后台管理脚手架，对齐 [mars-admin](https://gitee.com/Marsfactory/mars-admin) 能力模型：**用户 / 角色 / 菜单 / 部门 / 字典 / 参数 / 日志**，动态菜单路由与按钮级 RBAC。

技术栈：Spring Boot 4.1 + Vue 3 + Naive UI + MySQL + Redis。

## 功能概览

| 模块 | 说明 |
|------|------|
| 身份认证 | Session + CSRF，数据库用户 |
| 系统管理 | 用户、角色、菜单、部门、字典、参数 CRUD |
| 审计 | 操作日志、登录日志 |
| 控制台 | 统计卡片、快捷入口、最近登录 |
| 个人中心 | 资料修改、改密码、主题设置 |
| 动态导航 | `sys_navigation` 驱动侧边栏与前端路由 |
| 权限 | RBAC + `@PreAuthorize` + 前端 `can()` |

## 目录

```
Somirk-Admin/
├── platform-backend/     # Spring Boot 后端
├── platform-web/         # Vue 3 管理端
├── sql/somirk-system.sql # 完整初始化脚本（与 Flyway V1 同步）
├── deploy/compose.yml      # MySQL、Redis、MinIO
└── docs/                   # 开发文档（必读）
```

## 文档（新对话请先读）

| 文档 | 内容 |
|------|------|
| [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) | 环境、启动、加页面、排错 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 模块划分、权限与路由数据流 |
| [docs/ROADMAP.md](docs/ROADMAP.md) | 与 mars-admin 差距及迭代计划 |

## 快速启动

要求：JDK 25、Maven 3.9+、Node 24+、pnpm 11+、Docker。

```bash
docker compose -f deploy/compose.yml up -d
mvn -pl platform-backend/platform-boot -am clean package -DskipTests
java -jar platform-backend/platform-boot/target/platform-boot-0.1.0-SNAPSHOT.jar
```

```bash
cd platform-web && pnpm install && pnpm dev
```

- Web：http://localhost:5173  
- API：http://localhost:8080  
- 账号：**admin / Somirk@2026**

若曾使用旧版数据库结构，请先重建：

```bash
docker compose -f deploy/compose.yml down -v
docker compose -f deploy/compose.yml up -d
```

## 系统 API（`/api/v1/system`）

| 资源 | 路径 |
|------|------|
| 用户 | `users` |
| 角色 | `roles` |
| 菜单 | `menus` |
| 部门 | `depts` |
| 字典 | `dict/types`、`dict/data/{typeCode}` |
| 参数 | `configs` |
| 操作日志 | `oper-logs` |
| 登录日志 | `login-logs` |

新增前端页面需在 `platform-web/src/router/dynamic.ts` 的 `knownViews` 注册路径映射。

## 许可证

按项目实际需要补充。
