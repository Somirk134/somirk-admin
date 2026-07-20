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
    const payload = body as { username?: string; password?: string }
    const username = payload.username?.trim()
    if (!username) throw new Error('请输入用户名')
    const db = getDb()
    const registerGroup = db.configGroups.find(group => group.groupCode === 'register')
    const registerConfig = registerGroup ? JSON.parse(registerGroup.configValue) as { enabled?: boolean; needAudit?: boolean; defaultRole?: string } : {}
    if (registerConfig.enabled === false) throw new Error('系统暂未开放注册')
    if (db.users.some(user => user.username === username)) throw new Error('用户名已存在')
    const passwordGroup = db.configGroups.find(group => group.groupCode === 'password')
    const passwordConfig = passwordGroup ? JSON.parse(passwordGroup.configValue) as {
      minLength?: number
      maxLength?: number
      requireNumber?: boolean
    } : {}
    const password = payload.password || ''
    const minLength = passwordConfig.minLength ?? 6
    const maxLength = passwordConfig.maxLength ?? 20
    if (password.length < minLength || password.length > maxLength) {
      throw new Error(`密码长度需为 ${minLength}-${maxLength} 位`)
    }
    if (passwordConfig.requireNumber !== false && !/\d/.test(password)) {
      throw new Error('密码必须包含数字')
    }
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
  if (path === '/api/v1/auth/register/config' && method === 'GET') {
    const db = getDb()
    const registerGroup = db.configGroups.find(group => group.groupCode === 'register')
    const registerConfig = registerGroup ? JSON.parse(registerGroup.configValue) as { enabled?: boolean; needAudit?: boolean; defaultRole?: string } : {}
    return {
      enabled: registerConfig.enabled !== false,
      needAudit: registerConfig.needAudit === true,
      defaultRole: registerConfig.defaultRole ?? 'user'
    }
  }
  if (path === '/api/v1/auth/captcha' && method === 'GET') {
    const id = nextId('cap')
    const code = String(Math.floor(1000 + Math.random() * 9000))
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="100" height="40"><rect width="100%" height="100%" fill="#111"/><text x="50" y="26" fill="#fff" font-size="18" text-anchor="middle">${code}</text></svg>`
    return {
      captchaId: id,
      imageBase64: 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(svg)))
    }
  }
  if (path === '/api/v1/auth/login/config' && method === 'GET') {
    const db = getDb()
    const loginGroup = db.configGroups.find(group => group.groupCode === 'login')
    const loginConfig = loginGroup ? JSON.parse(loginGroup.configValue) as {
      captchaEnabled?: boolean
      captchaType?: string
      maxRetryCount?: number
      lockTime?: number
      rememberMe?: boolean
    } : {}
    return {
      captchaEnabled: loginConfig.captchaEnabled !== false,
      captchaType: loginConfig.captchaType ?? 'image',
      maxRetryCount: loginConfig.maxRetryCount ?? 5,
      lockTime: loginConfig.lockTime ?? 30,
      rememberMe: loginConfig.rememberMe !== false
    }
  }
  if (path === '/api/v1/site/branding' && method === 'GET') {
    const db = getDb()
    const systemGroup = db.configGroups.find(group => group.groupCode === 'system')
    const securityGroup = db.configGroups.find(group => group.groupCode === 'security')
    const system = systemGroup ? JSON.parse(systemGroup.configValue) as Record<string, unknown> : {}
    const security = securityGroup ? JSON.parse(securityGroup.configValue) as Record<string, unknown> : {}
    return {
      siteName: system.siteName || 'Somirk Admin',
      siteDescription: system.siteDescription || '个人开发者后台脚手架',
      siteLogo: system.siteLogo || '',
      copyright: system.copyright || '© Somirk',
      icp: system.icp || '',
      watermarkEnabled: !!system.watermarkEnabled,
      watermarkType: system.watermarkType || 'username',
      watermarkCustomText: system.watermarkCustomText || '',
      watermarkOpacity: system.watermarkOpacity ?? 0.1,
      disableDevtool: !!security.disableDevtool
    }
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
