import { dashboardOverview, dashboardStats, getDb, isAuthenticated } from '../db'
import type { MockDb } from '../db'
import { mockLogout } from '../auth'
import { nextId } from '../ids'
import type { Session } from '@/stores/session'
import type { PermissionPayload } from '@/types/permission'
import type { NavigationItem } from '@/types/navigation'
import type { UserProfile } from '@/api/profile'
import { filterNavigationByPermissions } from '@/utils/navigation'

/** mock 滑块验证码目标 X（设计稿坐标，含 padding） */
const sliderTargets = new Map<string, number>()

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

export function handleSession(method: string, path: string, body?: unknown, url = path) {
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
    const query = new URL(url, 'http://local').searchParams
    const type = (query.get('type') || 'image').toLowerCase()
    const id = nextId('cap')
    if (type === 'slider') {
      const targetX = 120 + Math.floor(Math.random() * 80)
      const targetY = 36 + Math.floor(Math.random() * 50)
      const pad = 10
      const piece = 48
      const storedX = targetX - pad
      sliderTargets.set(id, storedX)
      const bg = `<svg xmlns="http://www.w3.org/2000/svg" width="320" height="160">
        <defs>
          <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#3b82f6"/><stop offset="1" stop-color="#93c5fd"/></linearGradient>
          <linearGradient id="hill" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#059669"/><stop offset="1" stop-color="#065f46"/></linearGradient>
          <clipPath id="hole"><path d="M${targetX} ${targetY} h${piece * 0.7} a${piece * 0.18} ${piece * 0.18} 0 1 1 0 ${piece * 0.36} h${piece * 0.3} v${piece * 0.7} a${piece * 0.18} ${piece * 0.18} 0 1 1 -${piece * 0.36} 0 v${piece * 0.3} h-${piece} z"/></clipPath>
        </defs>
        <rect width="100%" height="100%" fill="url(#sky)"/>
        <path d="M0 110 Q80 70 160 100 T320 90 V160 H0Z" fill="url(#hill)" opacity="0.85"/>
        <circle cx="250" cy="36" r="22" fill="rgba(255,255,255,0.35)"/>
        <rect width="100%" height="100%" fill="rgba(15,23,42,0.45)" clip-path="url(#hole)"/>
      </svg>`
      const pieceSvg = `<svg xmlns="http://www.w3.org/2000/svg" width="${piece + pad * 2}" height="${piece + pad * 2}">
        <defs>
          <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#3b82f6"/><stop offset="1" stop-color="#93c5fd"/></linearGradient>
          <linearGradient id="hill" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#059669"/><stop offset="1" stop-color="#065f46"/></linearGradient>
        </defs>
        <g transform="translate(${pad - targetX},${pad - targetY})">
          <rect width="320" height="160" fill="url(#sky)"/>
          <path d="M0 110 Q80 70 160 100 T320 90 V160 H0Z" fill="url(#hill)" opacity="0.85"/>
          <circle cx="250" cy="36" r="22" fill="rgba(255,255,255,0.35)"/>
        </g>
        <rect x="${pad}" y="${pad}" width="${piece}" height="${piece}" rx="4" fill="none" stroke="rgba(255,255,255,0.85)" stroke-width="2"/>
      </svg>`
      return {
        captchaId: id,
        imageBase64: 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(bg))),
        sliderBase64: 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(pieceSvg))),
        sliderY: targetY - pad,
        type: 'slider'
      }
    }
    if (type === 'sms') {
      throw new Error('请先获取短信验证码')
    }
    const code = String(Math.floor(1000 + Math.random() * 9000))
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="100" height="40"><rect width="100%" height="100%" fill="#111"/><text x="50" y="26" fill="#fff" font-size="18" text-anchor="middle">${code}</text></svg>`
    return {
      captchaId: id,
      imageBase64: 'data:image/svg+xml;base64,' + btoa(unescape(encodeURIComponent(svg))),
      type: 'image'
    }
  }
  if (path === '/api/v1/auth/captcha/slider/check' && method === 'POST') {
    const payload = body as { captchaId?: string; x?: string }
    const id = payload.captchaId?.trim()
    if (!id) throw new Error('验证码已失效，请刷新后重试')
    const target = sliderTargets.get(id)
    if (target === undefined) throw new Error('验证码已失效，请刷新后重试')
    const parsedX = Number.parseInt(payload.x ?? '', 10)
    if (!Number.isFinite(parsedX) || Math.abs(parsedX - target) > 8) {
      throw new Error('滑块验证失败')
    }
    return 'ok'
  }
  if (path === '/api/v1/auth/captcha/sms' && method === 'POST') {
    const payload = body as { phone?: string }
    if (!payload.phone?.trim()) throw new Error('请输入手机号')
    return {
      captchaId: nextId('cap'),
      imageBase64: '',
      type: 'sms',
      phoneHint: payload.phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
    }
  }
  if (path === '/api/v1/auth/oauth/providers' && method === 'GET') {
    const db = getDb()
    const group = db.configGroups.find(item => item.groupCode === 'thirdParty')
    const cfg = group ? JSON.parse(group.configValue) as {
      wechat?: { enabled?: boolean }
      alipay?: { enabled?: boolean }
      github?: { enabled?: boolean }
    } : {}
    return [
      { provider: 'wechat', enabled: cfg.wechat?.enabled === true, label: '微信' },
      { provider: 'alipay', enabled: cfg.alipay?.enabled === true, label: '支付宝' },
      { provider: 'github', enabled: cfg.github?.enabled === true, label: 'GitHub' }
    ]
  }
  if (path.startsWith('/api/v1/auth/oauth/authorize/') && method === 'GET') {
    throw new Error('Mock 环境请关闭 mock 后联调真实 OAuth')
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
  if (path === '/api/v1/site/crypto-public-key' && method === 'GET') {
    return { enabled: false, scope: 'global', publicKey: '' }
  }
  if (path === '/api/v1/session/crypto-material' && method === 'GET') {
    requireAuth()
    return { privateKey: '', aesKey: '' }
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
  if (path === '/api/v1/dashboard/overview' && method === 'GET') {
    requireAuth()
    return dashboardOverview()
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
