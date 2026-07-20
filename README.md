<div align="center">

# Somirk Admin

![Java](https://img.shields.io/badge/Java-25-orange?style=flat-square&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-green?style=flat-square&logo=springboot)
![Vue](https://img.shields.io/badge/Vue-3.5-brightgreen?style=flat-square&logo=vue.js)
![Naive UI](https://img.shields.io/badge/Naive%20UI-2.44-blue?style=flat-square)
![License](https://img.shields.io/badge/License-Apache%202.0-yellow?style=flat-square)

**基于 Spring Boot 4 + Vue 3 的现代化后台管理系统**

[在线仓库](https://gitee.com/lancemorii-git/somirk-admin) | [开发文档](docs/DEVELOPMENT.md) | [架构说明](docs/ARCHITECTURE.md)

</div>

## 项目简介

Somirk Admin 是一套前后端分离的企业级后台管理脚手架，提供完整的 RBAC 权限体系、系统配置中心、监控日志、文件管理、代码生成、消息通知等能力。项目采用模块化分层设计，代码结构清晰，适合作为中小型后台管理系统的开发基础。

> 本项目参考 [Mars Admin](https://gitee.com/Marsfactory/mars-admin) 的功能布局与交互风格，技术栈与实现按 Somirk 自身需求独立演进。

## 技术栈

### 后端

| 技术 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 4.1.0 | 基础框架 |
| Java | 25 | 运行环境 |
| MyBatis-Flex | 1.11.8 | ORM 框架 |
| Spring Security | - | 认证鉴权（Session + CSRF） |
| Spring Session Redis | - | 分布式会话 |
| Sa-Token | 1.45.0 | 辅助 Token 签发（OAuth 回调等） |
| Flyway | - | 数据库版本迁移 |
| Redis | 8.x | 缓存 / 会话存储 |
| MySQL | 8.x | 关系型数据库 |
| MinIO | 8.5.x | 对象存储（可选） |
| AWS S3 SDK | - | S3 兼容存储（可选） |

### 前端（PC 管理后台）

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.5.40 | 前端框架 |
| Vite | 8.1.5 | 构建工具 |
| TypeScript | 6.0.3 | 类型安全 |
| Naive UI | 2.44.1 | UI 组件库 |
| Pinia | 4.0.2 | 状态管理 |
| Vue Router | 5.2.0 | 路由管理 |
| UnoCSS | 66.7.5 | 原子化 CSS |
| ECharts | 6.1.0 | 图表组件 |

## 项目结构

```
Somirk-Admin/
├── platform-backend/              # 后端工程
│   ├── platform-shared/           # 公共类型、工具
│   ├── platform-core/             # 业务核心
│   │   └── src/main/java/.../
│   │       ├── auth/              # 认证、验证码、OAuth
│   │       ├── authorization/     # 权限解析
│   │       ├── codegen/           # 代码生成
│   │       ├── configgroup/       # 配置分组
│   │       ├── dashboard/         # 控制台
│   │       ├── file/              # 文件管理
│   │       ├── identity/          # 用户身份
│   │       ├── integration/       # 邮件 / 短信 / 支付 / 推送
│   │       ├── message/           # 通知公告、即时通讯
│   │       ├── monitor/           # 系统监控
│   │       ├── navigation/        # 动态菜单
│   │       ├── profile/           # 个人中心
│   │       ├── security/          # 安全配置、接口加密
│   │       ├── session/           # 会话管理
│   │       ├── site/              # 站点品牌
│   │       └── system/            # 系统管理
│   └── platform-boot/             # 启动模块
│       └── src/main/resources/
│           ├── application.yml
│           └── db/migration/      # Flyway 迁移脚本
│
├── platform-web/                  # 前端工程
│   └── src/
│       ├── api/                   # API 接口定义
│       ├── components/            # 公共组件
│       ├── layouts/               # 布局组件
│       ├── router/                # 路由配置
│       ├── stores/                # Pinia 状态
│       ├── utils/                 # 工具函数
│       └── views/                 # 页面视图
│           ├── dashboard/         # 控制台
│           ├── system/            # 系统管理
│           ├── monitor/           # 系统监控
│           ├── log/               # 日志管理
│           ├── message/           # 消息中心
│           ├── file/              # 文件管理
│           └── tool/              # 系统工具
│
├── deploy/compose.yml             # Docker Compose（MySQL / Redis / MinIO）
├── sql/somirk-system.sql          # 完整初始化脚本（与 Flyway V1 同步）
└── docs/                          # 开发文档
```

## 功能特性

### 系统管理

- **用户管理** — 用户增删改查、角色分配、状态管理、密码重置、注册审核
- **角色管理** — 角色授权、菜单权限勾选
- **菜单管理** — 菜单树增删改查、路由与权限标识配置
- **字典管理** — 字典类型与字典数据维护
- **系统配置** — 12 个配置分组动态管理（站点、登录、注册、密码、邮件、短信、存储、推送、第三方、支付、安全等），支持刷新缓存与连通性测试

### 系统监控

- **在线用户** — 基于 Redis Session 查看当前在线用户，支持强制下线
- **定时任务** — 基于 Spring `TaskScheduler` + Cron 表达式调度，支持任务启停、立即执行与执行日志
- **服务监控** — 服务器 CPU、内存、磁盘、JVM 等信息采集展示
- **缓存监控** — Redis 连接状态、Key 数量与内存占用
- **接口访问** — API 访问日志记录与分页查询
- **服务器管理** — SSH 远程主机 CRUD、连接测试、Web 终端（xterm.js + Apache MINA SSHD）
- **SQL 监控** — 嵌入 Druid 控制台（慢 SQL、连接池、SQL 防火墙）

### 日志管理

- **登录日志** — 用户登录记录、登录 IP 与结果
- **操作日志** — 用户操作记录，支持分页查询与清理

### 消息中心

- **通知公告** — 公告发布与管理，支持站内信、邮件、钉钉 / 飞书 / 企业微信 Webhook 推送
- **即时通讯** — 私聊与群聊（REST API），消息收发与历史记录

### 文件管理

- **文件上传** — 支持本地 / MinIO / S3 兼容存储（阿里云 OSS、腾讯云 COS、RustFS 等）
- **文件分组** — 分组管理、文件重命名、移动与删除

### 代码生成

- **代码生成器** — 读取数据库表结构，生成 Entity / Mapper / Service / Controller / Vue 页面，支持预览与 ZIP 下载

### 控制台

- **数据概览** — 用户、角色、菜单、权限数量统计
- **快捷入口** — 常用功能一键跳转
- **更新日志** — 版本更新记录展示
- **系统信息** — 技术栈与运行环境信息
- **关于作者** — 项目介绍与仓库链接

### 安全特性

- **验证码** — 图片验证码、滑块验证码、短信验证码（登录时可配置启用）
- **接口加密** — RSA-OAEP + AES-GCM 请求/响应加解密，支持关闭 / 部分 / 全局三种模式
- **登录安全** — Session + CSRF 防护、登录失败限制（可配置）
- **权限控制** — 基于 RBAC 的菜单权限与按钮级权限（`@PreAuthorize` + 前端 `can()`）
- **多种登录方式** — 账号密码登录；第三方登录（微信 / 支付宝 / GitHub，需在系统配置中启用）

### 扩展服务（配置驱动，按需启用）

- **文件存储** — 本地存储 / MinIO / S3 兼容对象存储
- **短信服务** — 阿里云短信 / 腾讯云短信
- **支付服务** — 微信支付 APIv3（Native 下单）/ 支付宝（预下单、查单、退款）
- **推送服务** — 钉钉 / 飞书 / 企业微信 Webhook
- **邮件服务** — SMTP 邮件发送
- **社交登录** — 微信 / 支付宝 / GitHub OAuth

## 快速开始

### 环境准备

| 工具 | 版本 |
|------|------|
| JDK | 25 |
| Maven | 3.9+ |
| MySQL | 8.0+ |
| Redis | 7.0+ |
| Node.js | 24+ |
| pnpm | 11+ |
| Docker | 用于本地基础设施（可选） |

### 后端启动

**1. 启动基础设施（推荐 Docker）**

```bash
docker compose -f deploy/compose.yml up -d
```

将启动 MySQL 8.4、Redis 8、MinIO，数据持久化至 `deploy/data/`。

**2. 修改配置（如需要）**

编辑 `platform-backend/platform-boot/src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/somirk?...
    username: root
    password: root
  data:
    redis:
      host: localhost
      port: 6379
```

使用 Docker Compose 时，数据库账号为 `somirk / somirk_dev`。

**3. 编译并启动**

```bash
mvn -pl platform-backend/platform-boot -am clean package -DskipTests
java -jar platform-backend/platform-boot/target/platform-boot-0.1.0-SNAPSHOT.jar
```

后端默认运行在 `http://localhost:8080`，Flyway 将自动执行数据库迁移。

### 前端启动

```bash
cd platform-web
pnpm install
pnpm dev
```

前端默认运行在 `http://localhost:5173`。

### 默认账号

| 账号 | 密码 | 说明 |
|------|------|------|
| admin | Somirk@2026 | 超级管理员 |

> 支持开放注册（可在系统配置中设置是否需要审核）。

### 重建数据库

若本地数据库结构过旧，可清空后重新迁移：

```bash
docker compose -f deploy/compose.yml down -v
docker compose -f deploy/compose.yml up -d
# 重新启动后端，Flyway 将自动建表
```

## 配置说明

系统配置通过管理后台 **系统管理 → 系统配置** 页面维护，对应 `sys_config_group` 表，无需修改代码即可切换策略。

### 文件存储

| 方式 | 说明 |
|------|------|
| 本地存储 | 默认方式，文件存储在服务器本地目录 |
| MinIO | 分布式对象存储 |
| S3 兼容 | 阿里云 OSS、腾讯云 COS、RustFS 等 |

### 短信服务

| 服务商 | 说明 |
|--------|------|
| 阿里云 | 阿里云短信服务 |
| 腾讯云 | 腾讯云短信服务 |

### 支付服务

| 方式 | 说明 |
|------|------|
| 微信支付 | 微信支付 APIv3（Native 扫码） |
| 支付宝 | 支付宝开放平台 |

### 推送服务

| 方式 | 说明 |
|------|------|
| 钉钉 | Webhook 机器人推送 |
| 飞书 | Webhook 机器人推送 |
| 企业微信 | Webhook 机器人推送 |

### 社交登录

| 方式 | 说明 |
|------|------|
| 微信 | 微信开放平台网页授权 |
| 支付宝 | 支付宝账号授权登录 |
| GitHub | GitHub OAuth |

## 开发指引

### 新增业务页面

1. 在 `platform-backend` 对应包下创建 Entity / Mapper / Service / Controller
2. 在 `sys_navigation` 表中添加菜单记录（或通过菜单管理页面配置）
3. 在 `platform-web/src/router/dynamic.ts` 的 `knownViews` 中注册路由映射
4. 在 `platform-web/src/views/` 下创建 Vue 页面组件

详细步骤见 [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)。

### 权限控制

后端使用 Spring Security `@PreAuthorize`：

```java
@PreAuthorize("hasAuthority('system:user:add')")
@PostMapping
public void create(@RequestBody UserCreateRequest request) {
    // ...
}
```

前端使用 `can()` 函数控制按钮显示：

```typescript
import { usePermissionStore } from '@/stores/permission'

const permission = usePermissionStore()
if (permission.can('system:user:add')) {
  // 显示新增按钮
}
```

### 操作日志

通过 AOP 切面自动记录用户操作，日志可在 **日志管理 → 操作日志** 中查看。

更多架构与数据流说明见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 更新日志

### v0.2.0 (2026-07-20)

- 全局接口加密与共享 AES 密钥
- 滑块验证码登录与安全配置优化
- 文件存储配置接入上传链路
- 控制台首页四宫格布局优化

### v0.1.0 (2026-07-01)

- Somirk Admin 脚手架首发
- 系统管理、配置分组与监控模块
- Vue 3 + Spring Boot 前后端分离架构

## 参与贡献

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/your-feature`)
3. 提交更改 (`git commit -m 'Add some feature'`)
4. 推送到分支 (`git push origin feature/your-feature`)
5. 发起 Pull Request

## 开源协议

本项目基于 [Apache License 2.0](LICENSE) 开源。

## 联系作者

- **作者**: Somirk
- **Gitee**: [somirk-admin](https://gitee.com/lancemorii-git/somirk-admin)
- **微信**: 15035267995

---

<div align="center">

**如果这个项目对你有帮助，欢迎 Star 支持一下！**

</div>
