export interface ApiResponse<T> { data: T; traceId: string; timestamp: string }

let csrf: { headerName: string; token: string } | null = null

async function ensureCsrf() {
  if (!csrf) {
    const response = await fetch('/api/v1/session/csrf', { credentials: 'include' })
    const body = await response.json() as ApiResponse<typeof csrf>
    csrf = body.data
  }
  return csrf
}

export async function api<T>(url: string, init: RequestInit = {}): Promise<T> {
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

export async function login(username: string, password: string) {
  const token = await ensureCsrf()
  const body = new URLSearchParams({ username, password })
  const response = await fetch('/login', {
    method: 'POST', body, credentials: 'include',
    headers: token ? { 'Content-Type': 'application/x-www-form-urlencoded', [token.headerName]: token.token } : undefined,
    redirect: 'manual'
  })
  if (response.type !== 'opaqueredirect' && !response.ok && response.status !== 302) throw new Error('用户名或密码错误')
  csrf = null
}

