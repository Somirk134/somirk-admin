import { readFileSync, writeFileSync } from 'fs'
const root = 'E:/code/Somirk-Admin/platform-web'
let dynamic = readFileSync(root + '/src/router/dynamic.ts', 'utf8')
dynamic = dynamic.replace(
  "  '/system/login-log': () => import('@/views/system/LoginLogView.vue')\n}",
  `  '/system/login-log': () => import('@/views/system/LoginLogView.vue'),
  '/system/post': () => import('@/views/system/PostView.vue'),
  '/system/settings': () => import('@/views/system/SettingsView.vue'),
  '/system/file-config': () => import('@/views/system/FileConfigView.vue'),
  '/system/file': () => import('@/views/system/FileView.vue'),
  '/dev/codegen': () => import('@/views/dev/CodegenView.vue'),
  '/monitor/online': () => import('@/views/monitor/OnlineView.vue'),
  '/monitor/status': () => import('@/views/monitor/StatusView.vue'),
  '/message/notice': () => import('@/views/message/NoticeView.vue')
}`
)
writeFileSync(root + '/src/router/dynamic.ts', dynamic)

let system = readFileSync(root + '/src/api/system.ts', 'utf8')
system = system.replace(
  "  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs')\n}",
  `  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs'),
  posts: () => api<SystemPost[]>('/api/v1/system/posts'),
  createPost: (body: Record<string, unknown>) => api<string>('/api/v1/system/posts', { method: 'POST', headers: jsonHeaders, body: JSON.stringify(body) }),
  updatePost: (id: string, body: Record<string, unknown>) => api<void>('/api/v1/system/posts/' + id, { method: 'PUT', headers: jsonHeaders, body: JSON.stringify(body) }),
  deletePost: (id: string) => api<void>('/api/v1/system/posts/' + id, { method: 'DELETE' })
}`
)
writeFileSync(root + '/src/api/system.ts', system)
console.log('fixed dynamic and system api')
