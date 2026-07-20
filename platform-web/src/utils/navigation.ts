import type { NavigationItem } from '@/types/navigation'

/** 无需角色授权即可访问的页面（如首页） */
export function isPublicNavItem(item: NavigationItem) {
  return item.type === 'ROUTE' && !item.permission
}

/** 角色授权时可勾选的菜单树（排除公共页面） */
export function filterAssignableMenus(items: NavigationItem[]): NavigationItem[] {
  const result: NavigationItem[] = []
  for (const item of items) {
    if (isPublicNavItem(item)) continue
    const children = filterAssignableMenus(item.children)
    if (item.type === 'DIR') {
      if (children.length > 0) result.push({ ...item, children })
    } else {
      result.push({ ...item, children })
    }
  }
  return result
}

/** 按权限过滤侧栏菜单，公共页面始终保留 */
export function filterNavigationByPermissions(items: NavigationItem[], permissionCodes: string[]): NavigationItem[] {
  const result: NavigationItem[] = []
  for (const item of items) {
    if (!item.visible) continue
    const children = filterNavigationByPermissions(item.children, permissionCodes)
    if (item.type === 'ROUTE') {
      if (isPublicNavItem(item) || (item.permission && permissionCodes.includes(item.permission))) {
        result.push({ ...item, children: [] })
      }
    } else if (item.type === 'DIR') {
      if (children.length > 0) result.push({ ...item, children })
    } else {
      result.push({ ...item, children })
    }
  }
  return result
}

export const DATA_SCOPE_LABELS: Record<string, string> = {
  ALL: '全部数据权限',
  SELF: '仅本人数据权限'
}
