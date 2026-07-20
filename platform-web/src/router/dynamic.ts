import type { RouteRecordRaw } from 'vue-router'
import type { NavigationItem } from '@/types/navigation'

const knownViews: Record<string, () => Promise<unknown>> = {
  '/': () => import('@/views/DashboardView.vue'),
  '/system/user': () => import('@/views/system/UserView.vue'),
  '/system/role': () => import('@/views/system/RoleView.vue'),
  '/system/menu': () => import('@/views/system/MenuView.vue'),
  '/system/dict': () => import('@/views/system/DictView.vue'),
  '/system/settings': () => import('@/views/system/SettingsView.vue'),
  '/log/operlog': () => import('@/views/log/OperLogView.vue'),
  '/log/loginlog': () => import('@/views/log/LoginLogView.vue'),
  '/monitor/online': () => import('@/views/monitor/OnlineView.vue'),
  '/monitor/job': () => import('@/views/monitor/JobView.vue'),
  '/monitor/cache': () => import('@/views/monitor/CacheView.vue'),
  '/monitor/server': () => import('@/views/monitor/ServerView.vue'),
  '/monitor/server-manager': () => import('@/views/monitor/ServerManagerView.vue'),
  '/monitor/druid': () => import('@/views/monitor/DruidView.vue'),
  '/monitor/api-access': () => import('@/views/monitor/ApiAccessView.vue'),
  '/file/list': () => import('@/views/file/FileView.vue'),
  '/message/notice': () => import('@/views/message/NoticeView.vue'),
  '/message/chat': () => import('@/views/message/ChatView.vue'),
  '/tool/gen': () => import('@/views/tool/GenView.vue')
}

export function toRoutePath(path: string | null) {
  if (!path || path === '/') return ''
  return path.replace(/^\//, '')
}

function pathToRouteName(fullPath: string) {
  if (fullPath === '/') return 'nav-dashboard'
  return fullPath.slice(1).replace(/\//g, '-')
}

/** 启动时静态注册，避免动态路由尚未注入时访问页面报错 */
export function buildStaticViewRoutes(): RouteRecordRaw[] {
  return Object.entries(knownViews).map(([fullPath, component]) => ({
    path: toRoutePath(fullPath),
    name: pathToRouteName(fullPath),
    component,
    meta: { fullPath: fullPath === '/' ? '/' : fullPath }
  }))
}

export function enrichRouteMeta(path: string, items: NavigationItem[]) {
  const fullPath = path === '' ? '/' : path
  const item = flattenNavigation(items).find(node => node.type === 'ROUTE' && node.path === fullPath)
  if (!item) return {}
  return {
    title: item.name,
    permission: item.permission,
    source: item.source,
    icon: item.icon,
    fullPath: item.path
  }
}

export function legacyConfigRedirects(): RouteRecordRaw[] {
  return [
    { path: 'system/config', redirect: '/system/settings' },
    { path: 'system/file-config', redirect: { path: '/system/settings', query: { tab: 'storage' } } },
    { path: 'system/oper-log', redirect: '/log/operlog' },
    { path: 'system/login-log', redirect: '/log/loginlog' },
    { path: 'system/file', redirect: '/file/list' },
    { path: 'dev/codegen', redirect: { path: '/tool/gen' } },
    { path: 'monitor/status', redirect: '/monitor/server' },
    { path: 'system/dept', redirect: '/system/user' },
    { path: 'system/post', redirect: '/system/user' }
  ]
}

export function flattenNavigation(items: NavigationItem[]): NavigationItem[] {
  const result: NavigationItem[] = []
  const visit = (nodes: NavigationItem[] | null | undefined) => {
    if (!Array.isArray(nodes)) return
    for (const item of nodes) {
      result.push(item)
      if (Array.isArray(item.children) && item.children.length > 0) visit(item.children)
    }
  }
  visit(items)
  return result
}

export function routeNavigationItems(items: NavigationItem[]) {
  return flattenNavigation(items).filter(item => item.type === 'ROUTE' && item.path)
}
