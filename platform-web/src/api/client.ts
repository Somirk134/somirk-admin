export interface ApiResponse<T> { data: T; traceId: string; timestamp: string; encrypted?: boolean; detail?: string; title?: string }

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
import { buildAuthHeaders, clearAuthToken, getAuthTokenName, setAuthToken } from '@/utils/auth-token'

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
  const headers = buildAuthHeaders(new Headers(init.headers))
  if (useCrypto) {
    const cryptoHeaders = await buildCryptoHeaders()
    Object.entries(cryptoHeaders).forEach(([key, value]) => headers.set(key, value))
    if (init.body && typeof init.body === 'string' && headers.get('Content-Type')?.includes('application/json')) {
      init = { ...init, body: await encryptRequestBody(init.body) }
    }
  }
  const response = await fetch(url, { ...init, headers })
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
    clearAuthToken()
    resetCryptoSession()
    return
  }
  const headers = buildAuthHeaders()
  const response = await fetch('/api/v1/session/logout', {
    method: 'POST',
    headers
  })
  if (!response.ok) throw new Error('退出失败')
  clearAuthToken()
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

interface LoginResult {
  authenticated: boolean
  token?: string
  user: {
    id: string
    username: string
    displayName: string
    email: string
  }
}

/** 登录并预加载会话（参考 Mars Admin：先 getInfo 再跳转） */
export async function login(
  username: string,
  password: string,
  captcha?: { captchaId: string; captcha: string }
) {
  clearAuthToken()
  resetCryptoSession()
  const body = new URLSearchParams({ username, password })
  if (captcha?.captchaId) body.set('captchaId', captcha.captchaId)
  if (captcha?.captcha) body.set('captcha', captcha.captcha)
  const response = await fetch('/api/v1/auth/login', {
    method: 'POST',
    body,
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
  })
  if (!response.ok) {
    const problem = await response.json().catch(() => ({ detail: '用户名或密码错误' }))
    throw new Error(problem.detail ?? '用户名或密码错误')
  }
  const payload = await response.json() as ApiResponse<LoginResult>
  const headerToken = response.headers.get(getAuthTokenName())
  const token = payload.data?.token || headerToken
  if (!token) {
    throw new Error('登录成功但未获取到 Token')
  }
  setAuthToken(token, getAuthTokenName())

  await prepareAuthenticatedSession()
}

export function captureAuthTokenFromUrl() {
  const params = new URLSearchParams(window.location.search)
  const tokenName = getAuthTokenName()
  const token = params.get(tokenName) || params.get('token')
  if (!token) return false
  setAuthToken(token, tokenName)
  params.delete(tokenName)
  params.delete('token')
  params.delete('oauth')
  params.delete('provider')
  const query = params.toString()
  const nextUrl = `${window.location.pathname}${query ? `?${query}` : ''}${window.location.hash}`
  window.history.replaceState({}, '', nextUrl)
  return true
}
