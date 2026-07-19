# Somirk Platform

面向未来企业应用的模块化、插件化、跨端开发平台。当前仓库实现第一阶段可运行纵向基线。

## 目录

- `platform-backend`：Spring Boot 4.1 模块化单体、BFF、RBAC 与插件运行时
- `platform-web`：Vue 3、Naive UI、UnoCSS 现代工作台
- `platform-mobile`：UniApp X 移动端交互骨架
- `platform-contracts`：OpenAPI、插件清单 Schema 与设计令牌
- `plugins/demo-plugin`：PF4J 示例插件
- `deploy`：PostgreSQL、Redis、MinIO 本地基础设施
- `docs/architecture`：C4、ER 与关键时序图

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

访问 Web `http://localhost:5173`，演示账号为 `admin / Somirk@2026`。OpenAPI UI 位于 `http://localhost:8080/swagger-ui.html`。

示例插件构建产物位于 `plugins/demo-plugin/target/somirk-demo-plugin-0.1.0-SNAPSHOT.jar`，可在插件中心在线上传并启停。

> 演示账号 `admin / Somirk@2026` 使用数据库身份仓储（`sys_user`），权限来自租户角色授权。

