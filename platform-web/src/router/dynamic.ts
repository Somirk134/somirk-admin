import type { RouteRecordRaw } from 'vue-router'
import type { NavigationItem } from '@/types/navigation'

const knownViews: Record<string, () => Promise<unknown>> = {
  '/': () => import('@/views/WorkbenchView.vue'),
  '/plugins': () => import('@/views/PluginsView.vue'),
  '/system/user': () => import('@/views/system/UserView.vue'),
  '/system/role': () => import('@/views/system/RoleView.vue'),
  '/system/menu': () => import('@/views/system/MenuView.vue'),
  '/system/dept': () => import('@/views/system/DeptView.vue'),
  '/system/dict': () => import('@/views/system/DictView.vue'),
  '/system/config': () => import('@/views/system/ConfigView.vue'),
  '/system/oper-log': () => import('@/views/system/OperLogView.vue'),
  '/system/login-log': () => import('@/views/system/LoginLogView.vue')
}

export function resolveView(path: string | null) {
  if (path && knownViews[path]) return knownViews[path]
  return () => import('@/views/DynamicPlaceholderView.vue')
}

export function toRoutePath(path: string | null) {
  if (!path || path === '/') return ''
  return path.replace(/^\//, '')
}

export function buildChildRoutes(items: NavigationItem[]): RouteRecordRaw[] {
  const routes: RouteRecordRaw[] = []
  const visit = (nodes: NavigationItem[]) => {
    for (const item of nodes) {
      if (item.type === 'ROUTE' && item.path) {
        routes.push({
          path: toRoutePath(item.path),
          name: item.id,
          component: resolveView(item.path),
          meta: {
            title: item.name,
            permission: item.permission,
            source: item.source,
            icon: item.icon,
            fullPath: item.path
          }
        })
      }
      if (item.children.length > 0) visit(item.children)
    }
  }
  visit(items)
  return dedupeRoutes(routes)
}

function dedupeRoutes(routes: RouteRecordRaw[]) {
  const seen = new Set<string>()
  return routes.filter(route => {
    const key = String(route.path)
    if (seen.has(key)) return false
    seen.add(key)
    return true
  })
}

export function flattenNavigation(items: NavigationItem[]): NavigationItem[] {
  const result: NavigationItem[] = []
  const visit = (nodes: NavigationItem[]) => {
    for (const item of nodes) {
      result.push(item)
      if (item.children.length > 0) visit(item.children)
    }
  }
  visit(items)
  return result
}

export function navigationIcon(icon: string | null) {
  const map: Record<string, string> = {
    dashboard: 'i-carbon-dashboard',
    extension: 'i-carbon-plug',
    plug: 'i-carbon-plug',
    settings: 'i-carbon-settings',
    user: 'i-carbon-user',
    'user-role': 'i-carbon-user-role',
    menu: 'i-carbon-menu',
    'tree-view': 'i-carbon-tree-view',
    catalog: 'i-carbon-catalog',
    'settings-adjust': 'i-carbon-settings-adjust',
    document: 'i-carbon-document',
    login: 'i-carbon-login'
  }
  if (!icon) return 'i-carbon-circle-dash'
  return map[icon] ?? `i-carbon-${icon}`
}

export function routeNavigationItems(items: NavigationItem[]) {
  return flattenNavigation(items).filter(item => item.type === 'ROUTE' && item.path)
}
