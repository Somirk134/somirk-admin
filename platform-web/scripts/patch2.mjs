import { readFileSync, writeFileSync } from 'fs'
const root = 'E:/code/Somirk-Admin/platform-web'
function patch(rel, replacers) {
  let content = readFileSync(`${root}/${rel}`, 'utf8')
  for (const [from, to] of replacers) {
    if (!content.includes(from)) console.warn('WARN missing', rel)
    else content = content.replace(from, to)
  }
  writeFileSync(`${root}/${rel}`, content, 'utf8')
  console.log('patched', rel)
}
const postsApi = "  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs'),\n  posts: () => api<SystemPost[]>('/api/v1/system/posts'),\n  createPost: (body: Record<string, unknown>) => api<string>('/api/v1/system/posts', { method: 'POST', headers: jsonHeaders, body: JSON.stringify(body) }),\n  updatePost: (id: string, body: Record<string, unknown>) => api<void>('/api/v1/system/posts/' + id, { method: 'PUT', headers: jsonHeaders, body: JSON.stringify(body) }),\n  deletePost: (id: string) => api<void>('/api/v1/system/posts/' + id, { method: 'DELETE' })\n}"
patch('src/api/system.ts', [
  ['export interface LoginLog {', 'export interface SystemPost {\n  id: string\n  code: string\n  name: string\n  sort: number\n  status: string\n}\n\nexport interface LoginLog {'],
  ["  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs')\n}", postsApi + '\n}']
])
patch('src/views/LoginView.vue', [
  ["import { authPageThemeOverrides } from '@/theme/auth-page'", "import { authPageThemeOverrides } from '@/theme/auth-page'\nimport { mockLogin } from '@/mocks/auth'\nimport { useMock } from '@/mocks/dispatch'"],
  ["  loading.value = true\n  await new Promise(resolve => setTimeout(resolve, 400))\n  loading.value = false\n  message.success('登录成功（Mock）')\n}", "  loading.value = true\n  try {\n    await new Promise(resolve => setTimeout(resolve, 400))\n    if (useMock()) mockLogin(form.value.username, form.value.password)\n    message.success('登录成功')\n    await router.push('/')\n  } catch (error) {\n    message.error(error instanceof Error ? error.message : '登录失败')\n    refreshCaptcha()\n  } finally {\n    loading.value = false\n  }\n}"]
])
patch('src/router/dynamic.ts', [
  ["  '/system/login-log': () => import('@/views/system/LoginLogView.vue')\n}", "  '/system/login-log': () => import('@/views/system/LoginLogView.vue'),\n  '/system/post': () => import('@/views/system/PostView.vue'),\n  '/system/settings': () => import('@/views/system/SettingsView.vue'),\n  '/system/file-config': () => import('@/views/system/FileConfigView.vue'),\n  '/system/file': () => import('@/views/system/FileView.vue'),\n  '/dev/codegen': () => import('@/views/dev/CodegenView.vue'),\n  '/monitor/online': () => import('@/views/monitor/OnlineView.vue'),\n  '/monitor/status': () => import('@/views/monitor/StatusView.vue'),\n  '/message/notice': () => import('@/views/message/NoticeView.vue')\n}"]
])
