import { readFileSync, writeFileSync } from 'fs'
const root = 'E:/code/Somirk-Admin/platform-web'
function patch(rel, replacers) {
  let content = readFileSync(`${root}/${rel}`, 'utf8')
  for (const [from, to] of replacers) {
    if (!content.includes(from)) console.warn('WARN missing in', rel)
    content = content.replace(from, to)
  }
  writeFileSync(`${root}/${rel}`, content, 'utf8')
  console.log('patched', rel)
}
patch('src/api/client.ts', [[`export async function api<T>(url: string, init: RequestInit = {}): Promise<T> {\n  const method = (init.method ?? 'GET').toUpperCase()`, `import { mockDispatch, useMock } from '@/mocks/dispatch'\n\nexport async function api<T>(url: string, init: RequestInit = {}): Promise<T> {\n  if (useMock()) return mockDispatch<T>(url, init)\n  const method = (init.method ?? 'GET').toUpperCase()`], [`export async function logout() {\n  const token = await ensureCsrf()`, `export async function logout() {\n  if (useMock()) {\n    const { mockLogout } = await import('@/mocks/auth')\n    mockLogout()\n    csrf = null\n    return\n  }\n  const token = await ensureCsrf()`]])
patch('src/api/profile.ts', [[`export interface DashboardStats {\n  userCount: number\n  moduleCount: number\n  todayLoginCount: number\n  onlineUserCount: number\n  recentLogins: Array<{\n    username: string\n    ip: string\n    status: string\n    createdAt: string\n  }>\n}`, `export interface DashboardStats {\n  userCount: number\n  roleCount: number\n  menuCount: number\n  permissionCount: number\n}`]])
console.log('done')
