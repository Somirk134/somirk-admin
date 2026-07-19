/**
 * Plugin Host — 未来用于 ESM 动态加载插件前端页面。
 *
 * 预期用法：
 *   const module = await pluginHost.load(metadata.frontend)
 *   module.register?.(app)
 */
export interface PluginHostMetadata {
  id: string
  frontend?: string
}

export async function loadPluginModule(_metadata: PluginHostMetadata): Promise<unknown> {
  throw new Error('插件前端动态加载尚未实现，请在后续版本接入 importmap / module federation。')
}

export const pluginHost = {
  load: loadPluginModule
}
