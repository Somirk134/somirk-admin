import { readFileSync, writeFileSync } from 'fs'
const p = 'E:/code/Somirk-Admin/platform-web/src/api/system.ts'
let c = readFileSync(p, 'utf8')
if (!c.includes('posts:')) {
  c = c.replace(
    "  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs')\n}",
    `  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs'),
  posts: () => api<SystemPost[]>('/api/v1/system/posts'),
  createPost: (body: Record<string, unknown>) => api<string>('/api/v1/system/posts', { method: 'POST', headers: jsonHeaders, body: JSON.stringify(body) }),
  updatePost: (id: string, body: Record<string, unknown>) => api<void>('/api/v1/system/posts/' + id, { method: 'PUT', headers: jsonHeaders, body: JSON.stringify(body) }),
  deletePost: (id: string) => api<void>('/api/v1/system/posts/' + id, { method: 'DELETE' })
}`
  )
  writeFileSync(p, c)
}
let d = readFileSync('E:/code/Somirk-Admin/platform-web/src/views/DashboardView.vue', 'utf8')
d = d.replace('show-arrow="hover"', ':show-arrow="true"')
writeFileSync('E:/code/Somirk-Admin/platform-web/src/views/DashboardView.vue', d)
console.log('fixed')
