import { dashboardStats, getDb, isAuthenticated } from '../db'
import type { MockDb } from '../db'
import { mockLogout } from '../auth'
import { nextId } from '../ids'
import type { Session } from '@/stores/session'
import type { PermissionPayload } from '@/types/permission'
import type { NavigationItem } from '@/types/navigation'
import type { UserProfile } from '@/api/profile'
import { filterNavigationByPermissions } from '@/utils/navigation'

function requireAuth() {
  if (!isAuthenticated()) throw new Error('未登录')
}

function resolveUserPermissionCodes(db: MockDb): string[] {
  const userId = db.session?.user.id
  if (!userId) return []
  const user = db.users.find(item => item.id === userId)
  if (!user) return []
  const codes = new Set<string>()
  for (const roleId of user.roleIds) {
    const role = db.roles.find(item => item.id === roleId)
    role?.permissionCodes.forEach(code => codes.add(code))
  }
  return [...codes]
}

export function handleSession(method: string, path: string, body?: unknown) {
  if (path === '/api/v1/session/csrf' && method === 'GET') {
    return { headerName: 'X-XSRF-TOKEN', token: 'mock-csrf-token' }
  }
  if (path === '/api/v1/auth/register' && method === 'POST') {
    const payload = body as { username?: string }
    const username = payload.username?.trim()
    if (!username) throw new Error('请输入用户名')
    const db = getDb()
    if (db.users.some(user => user.username === username)) throw new Error('用户名已存在')
    const registerGroup = db.configGroups.find(group => group.groupCode === 'register')
    const registerConfig = registerGroup ? JSON.parse(registerGroup.configValue) as { needAudit?: boolean; defaultRole?: string } : {}
    const role = db.roles.find(item => item.code === (registerConfig.defaultRole ?? 'user'))
    const needAudit = registerConfig.needAudit === true
    db.users.push({
      id: nextId('u'),
      username,
      displayName: username,
      email: '',
      phone: '',
      gender: 0,
      status: needAudit ? 'PENDING' : 'ACTIVE',
      isQuit: false,
      deptId: null,
      deptName: '',
      roleIds: role ? [role.id] : [],
      createdAt: new Date().toISOString().slice(0, 19).replace('T', ' ')
    })
    return needAudit ? 'needAudit' : 'ok'
  }
  if (path === '/api/v1/session' && method === 'GET') {
    requireAuth()
    const db = getDb()
    const codes = resolveUserPermissionCodes(db)
    return {
      ...db.session,
      permissions: codes,
      grants: codes.map(code => ({ code, type: 'ACTION' as const }))
    } as Session
  }
  if (path === '/api/v1/session/logout' && method === 'POST') {
    mockLogout()
    return null
  }
  return undefined
}

export function handleNavigation(method: string, path: string) {
  if (path === '/api/v1/navigation' && method === 'GET') {
    requireAuth()
    const db = getDb()
    const codes = resolveUserPermissionCodes(db)
    return filterNavigationByPermissions(db.navigation, codes) as NavigationItem[]
  }
  return undefined
}

export function handlePermissions(method: string, path: string) {
  if (path === '/api/v1/permissions/codes' && method === 'GET') {
    requireAuth()
    const codes = resolveUserPermissionCodes(getDb())
    const payload: PermissionPayload = {
      permissions: codes,
      grants: codes.map(code => ({ code, type: 'ACTION' as const }))
    }
    return payload
  }
  return undefined
}

export function handleDashboard(method: string, path: string) {
  if (path === '/api/v1/dashboard/stats' && method === 'GET') {
    requireAuth()
    return dashboardStats()
  }
  return undefined
}

export function handleProfile(method: string, path: string, body?: unknown) {
  const db = getDb()
  if (path === '/api/v1/profile' && method === 'GET') {
    requireAuth()
    return db.profile as UserProfile
  }
  if (path === '/api/v1/profile' && method === 'PUT') {
    requireAuth()
    db.profile = { ...db.profile, ...(body as Partial<UserProfile>) }
    if (db.session) db.session.user.displayName = db.profile.displayName
    return db.profile
  }
  if (path === '/api/v1/profile/password' && method === 'PUT') {
    requireAuth()
    return null
  }
  return undefined
}
