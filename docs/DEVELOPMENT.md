# Somirk Admin 开发指南

本文档供新对话或新成员快速接手，无需翻阅历史聊天记录。

## 1. 环境要求

| 工具 | 版本 |
|------|------|
| JDK | 25 |
| Maven | 3.9+ |
| Node.js | 24+ |
| pnpm | 11+ |
| Docker Desktop | 用于 PostgreSQL / Redis |

仓库：`https://gitee.com/lancemorii-git/somirk-admin.git`  
主分支：`master`

## 2. 首次启动

```powershell
# 1. 基础设施
docker compose -f deploy/compose.yml up -d

# 2. 后端（仓库根目录）
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.2"
mvn -pl platform-backend/platform-boot -am clean package -DskipTests
java -jar platform-backend/platform-boot/target/platform-boot-0.1.0-SNAPSHOT.jar

# 3. 前端
cd platform-web
pnpm install
pnpm dev
```

- 前端：http://localhost:5173  
- 后端：http://localhost:8080  
- 演示账号：**admin / Somirk@2026**

## 3. 数据库与 Flyway

- **唯一迁移文件**：`platform-backend/platform-boot/src/main/resources/db/migration/V1__somirk_init.sql`
- **初始化脚本**：`platform-backend/platform-boot/src/main/resources/database/somirk-system.sql`（空库执行，含表结构 + 必要种子数据）
- 后端启动时 Flyway 自动执行迁移

### 重建数据库（修改过 V1 后必须执行）

```powershell
docker compose -f deploy/compose.yml down -v
docker compose -f deploy/compose.yml up -d
```

否则会因 checksum 不一致或旧表结构导致启动失败。

### 后续 schema 变更

新增 `V2__描述.sql`、`V3__...`，**禁止**修改已提交到远程的 V1 内容。

## 4. 常用命令

```powershell
# 后端测试
mvn -pl platform-backend/platform-boot -am test

# API 文档（后端启动后）
# Swagger UI: http://localhost:8080/swagger-ui.html
# OpenAPI JSON: http://localhost:8080/v3/api-docs

# 前端类型检查
cd platform-web
pnpm exec vue-tsc --noEmit

# 前端构建
pnpm build
```

## 5. 配置项

`platform-backend/platform-boot/src/main/resources/application.yml`

| 变量 | 默认 | 说明 |
|------|------|------|
| `DB_URL` | `jdbc:mysql://localhost:3306/somirk?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true` | 数据库 |
| `DB_USERNAME` / `DB_PASSWORD` | somirk / somirk_dev | |
| `REDIS_HOST` / `REDIS_PORT` | localhost / 6379 | Session |
| `SERVER_PORT` | 8080 | |
| `PERMISSION_CACHE` | memory | 权限缓存 |

## 6. 新增一个管理页面（完整清单）

以「岗位管理」为例（尚未实现，见 ROADMAP）：

### 6.1 数据库

```sql
-- V2__sys_post.sql
CREATE TABLE sys_post (...);
INSERT INTO sys_permission (id, code, name, type) VALUES (...);
INSERT INTO sys_navigation (...) VALUES ('system-post', 'system', '岗位管理', '/system/post', ...);
```

### 6.2 后端

1. `platform-core/.../system/entity/SysPost.java`
2. `mapper/SysPostMapper.java`
3. `SystemAdminService` 或独立 `PostService` 增加 CRUD
4. 在对应 `System*Controller`（或新建 `SystemPostController`）增加 `/api/v1/system/posts` 端点
5. 方法上加 `@PreAuthorize("@perm.check('system:post:list')")` 等；写请求体使用 `@Valid` DTO
6. 写操作会被 `OperLogAspect`（`System*Controller` 切面）自动记操作日志

### 6.3 前端

1. `platform-web/src/views/system/PostView.vue`
2. `platform-web/src/api/system.ts` 增加 API 函数
3. `platform-web/src/router/dynamic.ts`：

```ts
'/system/post': () => import('@/views/system/PostView.vue'),
```

4. 按钮权限：`permission.can('system:post:add')`

### 6.4 验证

1. 用 admin 登录，侧边栏应出现新菜单
2. 去掉角色权限后菜单与按钮应隐藏
3. 直接访问 URL 时路由守卫应拦截

## 7. 权限码规范

| type | 用途 | 示例 |
|------|------|------|
| MENU | 菜单可见性 | `dashboard:view` |
| API | 接口访问 | `system:user:list` |
| ACTION | 按钮/写操作 | `system:user:add` |

角色保存时通过 `sys_role_permission` 关联。超级管理员种子数据已关联全部权限。

## 8. 前端代理

开发时 Vite 将 `/api` 代理到 `http://localhost:8080`（见 `platform-web/vite.config.ts`）。  
认证使用 **Sa-Token Header Token**（`Authorization` 或配置的 token 名，见 `utils/auth-token.ts`），非 Cookie Session。

## 9. 代码风格约定

- 后端：Java 25，包名 `com.somirk.platform.*`
- 前端：`<script setup lang="ts">`，Naive UI 组件
- 不引入多租户、PF4J 插件、OAuth2 授权服务器等与当前脚手架无关的模块
- 保持 diff 最小，与相邻文件风格一致

## 10. 故障排查

| 现象 | 处理 |
|------|------|
| 前端 `resetNavigationRoutes` 报错 | 删除 `platform-web/src/router/index.js` 等编译残留，只用 `.ts` |
| `/api/v1/session` 502 | 确认后端 8080 已启动 |
| Flyway checksum 失败 | `docker compose down -v` 重建库 |
| 菜单有但页面空白 | 检查 `dynamic.ts` 是否注册 `knownViews` |
| 按钮显示但接口 403 | 检查 `sys_permission` 与 `@PreAuthorize` 权限码是否一致 |

## 11. 个人中心与控制台 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/v1/dashboard/stats` | 控制台统计（需 `dashboard:view`） |
| GET | `/api/v1/profile` | 当前用户资料 |
| PUT | `/api/v1/profile` | 更新资料（displayName、email、phone、avatar） |
| PUT | `/api/v1/profile/password` | 修改密码 |
| POST | `/api/v1/session/logout` | 退出登录 |

个人中心路由：`/profile`（静态路由，无需 `sys_navigation` 种子）。

## 12. API 响应与异常约定

与 [ARCHITECTURE.md §5](./ARCHITECTURE.md#5-api-约定) 一致，开发时注意：

- **成功**：Controller 返回业务对象即可；`/api/v1/**` 由 `ApiResponseBodyAdvice` 包装为 `{ data, traceId, timestamp }`
- **分页**：统一 `PageResult<T>`，前端 `client.ts` 中 `PageResult` 类型与之对应
- **业务错误**：Service 层抛 `ApiExceptions.*(...)`，勿直接 `throw new IllegalArgumentException`
- **校验**：请求 DTO 使用 `@Valid`；校验失败由 `ApiExceptionHandler` 返回 400 ProblemDetail
- **过滤器/登录**：非 MVC 场景用 `ApiProblemWriter` 写 JSON 错误

前端 `api()` 在 `!response.ok` 时解析 `ApiProblem` 并抛出 `ApiClientError`（含 `code`、`traceId`）。

## 13. 相关文档

- [ARCHITECTURE.md](./ARCHITECTURE.md) — 模块与数据流
- [ROADMAP.md](./ROADMAP.md) — 功能规划与迭代计划
- [../README.md](../README.md) — 项目概览
