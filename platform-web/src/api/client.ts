export interface ApiResponse<T> { data: T; traceId: string; timestamp: string; encrypted?: boolean; detail?: string; title?: string }

let csrf: { headerName: string; token: string } | null = null

async function ensureCsrf() {
  if (!csrf) {
    const response = await fetch('/api/v1/session/csrf', { credentials: 'include' })
    if (!response.ok) {
      throw new Error('无法连接后端服务，请确认后端已启动（端口 8080）')
    }
    const text = await response.text()
    if (!text) {
      throw new Error('后端返回空响应，请确认服务正常运行')
    }
    const body = JSON.parse(text) as ApiResponse<typeof csrf>
    csrf = body.data
  }
  return csrf
}

import { mockDispatch, useMock } from '@/mocks/dispatch'
import {
  buildCryptoHeaders,
  decryptResponsePayload,
  encryptRequestBody,
  loadCryptoConfig,
  loadPrivateKeyMaterial,
  resetCryptoSession,
  shouldUseCrypto
} from '@/utils/api-crypto'

/** 认证等公开接口后端不做加解密，前端也不应加密请求体 */
function isPublicApiUrl(url: string) {
  return url.startsWith('/api/v1/auth/') || url.startsWith('/api/v1/session/csrf')
}

export async function api<T>(url: string, init: RequestInit = {}): Promise<T> {
  if (useMock()) return mockDispatch<T>(url, init)
  await loadCryptoConfig()
  const useCrypto = shouldUseCrypto() && !isPublicApiUrl(url)
  if (useCrypto) {
    await loadPrivateKeyMaterial()
  }
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    const token = await ensureCsrf()
    if (token) headers.set(token.headerName, token.token)
  }
  if (useCrypto) {
    const cryptoHeaders = await buildCryptoHeaders()
    Object.entries(cryptoHeaders).forEach(([key, value]) => headers.set(key, value))
    if (init.body && typeof init.body === 'string' && headers.get('Content-Type')?.includes('application/json')) {
      init = { ...init, body: await encryptRequestBody(init.body) }
    }
  }
  const response = await fetch(url, { ...init, headers, credentials: 'include' })
  const raw = await response.json()
  const body = await decryptResponsePayload<ApiResponse<T> & { detail?: string; title?: string }>(raw)
  if (!response.ok) {
    throw new Error(body.detail ?? body.title ?? '请求失败')
  }
  if (body.data === undefined) {
    throw new Error('接口返回数据无效')
  }
  return body.data as T
}

export async function logout() {
  if (useMock()) {
    const { mockLogout } = await import('@/mocks/auth')
    mockLogout()
    csrf = null
    resetCryptoSession()
    return
  }
  const token = await ensureCsrf()
  const response = await fetch('/api/v1/session/logout', {
    method: 'POST',
    credentials: 'include',
    headers: token ? { [token.headerName]: token.token } : undefined
  })
  if (!response.ok) throw new Error('退出失败')
  csrf = null
  resetCryptoSession()
}

/** 登录后预加载会话、权限与菜单（参考 Mars Admin login → getInfo） */
export async function prepareAuthenticatedSession() {
  await loadCryptoConfig(true)
  await loadPrivateKeyMaterial(true)

  const { useSessionStore } = await import('@/stores/session')
  const { usePermissionStore } = await import('@/stores/permission')
  const { useNavigationStore } = await import('@/stores/navigation')
  const { resetNavigationRoutes } = await import('@/router')

  useSessionStore().reset()
  usePermissionStore().reset()
  useNavigationStore().reset()
  resetNavigationRoutes()

  await useSessionStore().load()
  await usePermissionStore().load(true)
  await useNavigationStore().load(true)
}

/** 登录并预加载会话（参考 Mars Admin：先 getInfo 再跳转） */
export async function login(
  username: string,
  password: string,
  captcha?: { captchaId: string; captcha: string }
) {
  csrf = null
  resetCryptoSession()
  const token = await ensureCsrf()
  const body = new URLSearchParams({ username, password })
  if (captcha?.captchaId) body.set('captchaId', captcha.captchaId)
  if (captcha?.captcha) body.set('captcha', captcha.captcha)
  const response = await fetch('/api/v1/auth/login', {
    method: 'POST',
    body,
    credentials: 'include',
    headers: token
      ? { 'Content-Type': 'application/x-www-form-urlencoded', [token.headerName]: token.token }
      : { 'Content-Type': 'application/x-www-form-urlencoded' }
  })
  if (!response.ok) {
    csrf = null
    const problem = await response.json().catch(() => ({ detail: '用户名或密码错误' }))
    throw new Error(problem.detail ?? '用户名或密码错误')
  }
  csrf = null

  await prepareAuthenticatedSession()
}
