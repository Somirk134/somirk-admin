-- Somirk Admin 系统初始化脚本
-- 生产环境推荐使用 Flyway 迁移（platform-boot/src/main/resources/db/migration/V1~V6）
-- 本文件用于快速了解核心表结构与种子数据范围

\echo 'Somirk Admin uses Flyway migrations V1__platform_baseline through V7__dict_and_config.'
\echo 'Run the Spring Boot application to apply migrations automatically.'

-- 核心模块：
--   sys_user / sys_role / sys_permission / sys_navigation / sys_dept
--   sys_tenant / sys_tenant_member / sys_member_role / sys_role_permission
-- 演示账号：admin / Somirk@2026
