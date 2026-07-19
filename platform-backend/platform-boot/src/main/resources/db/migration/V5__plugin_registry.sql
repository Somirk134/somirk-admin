-- sys_permission 增加 type 列（若 V4 已执行则跳过语义冲突；插件注册使用 type 字段）
-- 为插件迁移与状态查询补充索引

CREATE INDEX IF NOT EXISTS idx_platform_plugin_state ON platform_plugin(state);
CREATE INDEX IF NOT EXISTS idx_platform_plugin_version_plugin ON platform_plugin_version(plugin_id, installed_at DESC);
