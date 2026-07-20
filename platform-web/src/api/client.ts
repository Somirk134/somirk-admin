export interface ApiResponse<T> { data: T; traceId: string; timestamp: string }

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

export async function api<T>(url: string, init: RequestInit = {}): Promise<T> {
  if (useMock()) return mockDispatch<T>(url, init)
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    const token = await ensureCsrf()
    if (token) headers.set(token.headerName, token.token)
  }
  const response = await fetch(url, { ...init, headers, credentials: 'include' })
  if (!response.ok) {
    const problem = await response.json().catch(() => ({ detail: response.statusText }))
    throw new Error(problem.detail ?? '请求失败')
  }
  return (await response.json() as ApiResponse<T>).data
}

export async function logout() {
  if (useMock()) {
    const { mockLogout } = await import('@/mocks/auth')
    mockLogout()
    csrf = null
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
}

export async function login(
  username: string,
  password: string,
  captcha?: { captchaId: string; captcha: string }
) {
  csrf = null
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
}

