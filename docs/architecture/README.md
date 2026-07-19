# Somirk Platform 第一阶段架构

## C4 容器视图

```mermaid
flowchart LR
  User["企业用户"] --> Web["Vue 3 Web / BFF Cookie"]
  Mobile["UniApp X / OAuth2 PKCE"] --> Boot["Spring Boot 模块化单体"]
  Web --> Boot
  Boot --> PG[("PostgreSQL")]
  Boot --> Redis[("Redis Session / Cache")]
  Boot --> MinIO[("MinIO Object Storage")]
  Boot --> Runtime["PF4J 插件运行时"]
  Runtime --> Plugin["隔离插件包"]
```

## 模块依赖

```mermaid
flowchart TD
  Boot["platform-boot"] --> Core["platform-core"]
  Core --> Shared["platform-shared"]
  Core --> API["platform-plugin-api"]
  Demo["demo-plugin"] --> API
  Demo -. "PF4J 运行时加载" .-> Core
```

核心模块不能依赖具体插件；插件只能依赖公开插件 API。后续身份、租户、权限等模块拆分时仍保持该依赖方向。

## BFF 登录时序

```mermaid
sequenceDiagram
  actor User as 用户
  participant Web as Vue Web
  participant BFF as Spring Security BFF
  participant Redis as Redis Session
  User->>Web: 输入账号密码
  Web->>BFF: GET /api/v1/session/csrf
  BFF-->>Web: CSRF Token + Cookie
  Web->>BFF: POST /login + CSRF
  BFF->>Redis: 创建服务端会话
  BFF-->>Web: HttpOnly SOMIRK_SESSION
  Web->>BFF: GET /api/v1/session
  BFF-->>Web: 用户、租户、权限（不返回 OAuth Token）
```

## 插件生命周期

```mermaid
sequenceDiagram
  actor Admin as 平台管理员
  participant API as 插件管理 API
  participant Runtime as PF4J Runtime
  participant Registry as 贡献注册表
  Admin->>API: 上传插件包
  API->>Runtime: 校验并 loadPlugin
  Runtime->>Registry: 注册菜单、Widget、数据贡献
  API-->>Admin: STARTED
  Admin->>API: stop
  API->>Registry: 阻止新访问并注销贡献
  API->>Runtime: stopPlugin / 关闭类加载器
  API-->>Admin: STOPPED
```

## 核心 ER 图

```mermaid
erDiagram
  SYS_TENANT ||--o{ SYS_TENANT_MEMBER : contains
  SYS_USER ||--o{ SYS_TENANT_MEMBER : joins
  SYS_TENANT ||--o{ SYS_ROLE : owns
  SYS_TENANT_MEMBER ||--o{ SYS_MEMBER_ROLE : assigned
  SYS_ROLE ||--o{ SYS_MEMBER_ROLE : grants
  SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : includes
  SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : mapped
  SYS_TENANT ||--o{ SYS_WORKBENCH_LAYOUT : scopes
  SYS_USER ||--o{ SYS_WORKBENCH_LAYOUT : customizes
  PLATFORM_PLUGIN ||--o{ PLATFORM_PLUGIN_VERSION : versions
  SYS_TENANT ||--o{ PLATFORM_PLUGIN_CONFIG : configures
  PLATFORM_PLUGIN ||--o{ PLATFORM_PLUGIN_CONFIG : provides
```

