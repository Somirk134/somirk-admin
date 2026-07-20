import { getDb } from '../db'
import { nextId } from '../ids'

import type { NavigationItem } from '@/types/navigation'

function requireAuth() {
  if (!getDb().authenticated) throw new Error('未登录')
}

function parseBody(init?: RequestInit) {
  if (!init?.body) return undefined
  return JSON.parse(String(init.body))
}

function idFrom(path: string, prefix: string) {
  const m = path.match(new RegExp('^/api/v1/system/' + prefix + '/([^/]+)$'))
  return m ? m[1] : null
}

function upsertMenu(nodes: NavigationItem[], item: NavigationItem): boolean {
  if (item.parentId) {
    for (const node of nodes) {
      if (node.id === item.parentId) {
        const index = node.children.findIndex(child => child.id === item.id)
        const next: NavigationItem = {
          ...item,
          source: 'PLATFORM',
          children: index >= 0 ? node.children[index].children : []
        }
        if (index >= 0) node.children[index] = next
        else node.children.push(next)
        node.children.sort((a, b) => a.sort - b.sort)
        return true
      }
      if (upsertMenu(node.children, item)) return true
    }
    return false
  }

  const index = nodes.findIndex(node => node.id === item.id)
  const next: NavigationItem = {
    ...item,
    source: 'PLATFORM',
    children: index >= 0 ? nodes[index].children : []
  }
  if (index >= 0) nodes[index] = next
  else nodes.push(next)
  nodes.sort((a, b) => a.sort - b.sort)
  return true
}

function removeMenu(nodes: NavigationItem[], id: string): boolean {
  const index = nodes.findIndex(node => node.id === id)
  if (index >= 0) {
    nodes.splice(index, 1)
    return true
  }
  for (const node of nodes) {
    if (removeMenu(node.children, id)) return true
  }
  return false
}

export function handleSystem(method: string, path: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const body = parseBody(init)

  if (path === '/api/v1/system/users' && method === 'GET') return db.users
  if (path === '/api/v1/system/users' && method === 'POST') {
    const id = nextId('u')
    db.users.push({
      ...(body as object),
      id,
      status: (body as { status?: string }).status ?? 'ACTIVE',
      isQuit: false,
      deptId: null,
      deptName: '',
      createdAt: new Date().toISOString().slice(0, 19).replace('T', ' ')
    } as never)
    return id
  }
  const userActionMatch = path.match(/^\/api\/v1\/system\/users\/([^/]+)\/(approve|reject|reset-password|quit)$/)
  if (userActionMatch && method === 'POST') {
    const id = userActionMatch[1]
    const action = userActionMatch[2]
    const user = db.users.find(u => u.id === id)
    if (!user) throw new Error('用户不存在')
    if (action === 'approve') user.status = 'ACTIVE'
    if (action === 'reject') user.status = 'REJECTED'
    if (action === 'quit') user.isQuit = !user.isQuit
    return null
  }
  if (method === 'PUT' && path.startsWith('/api/v1/system/users/')) { const id = idFrom(path, 'users'); const i = db.users.findIndex(u => u.id === id); if (i >= 0) db.users[i] = { ...db.users[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/users/')) { const id = idFrom(path, 'users'); db.users = db.users.filter(u => u.id !== id); return null }

  if (path === '/api/v1/system/roles' && method === 'GET') return db.roles
  if (path === '/api/v1/system/roles' && method === 'POST') {
    const id = nextId('r')
    db.roles.push({
      ...(body as object),
      id,
      builtIn: false,
      memberCount: 0,
      dataScope: (body as { dataScope?: string }).dataScope ?? 'ALL'
    } as never)
    return id
  }
  if (method === 'PUT' && path.startsWith('/api/v1/system/roles/')) { const id = idFrom(path, 'roles'); const i = db.roles.findIndex(r => r.id === id); if (i >= 0) db.roles[i] = { ...db.roles[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/roles/')) { const id = idFrom(path, 'roles'); db.roles = db.roles.filter(r => r.id !== id); return null }

  if (path === '/api/v1/system/permissions' && method === 'GET') return db.roles.flatMap(r => r.permissionCodes)
  if (path === '/api/v1/system/menus' && method === 'GET') return db.navigation
  if (path === '/api/v1/system/menus' && method === 'POST') {
    const item = body as NavigationItem
    upsertMenu(db.navigation, {
      ...item,
      children: item.children ?? [],
      source: 'PLATFORM'
    })
    return null
  }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/menus/')) {
    const id = idFrom(path, 'menus')
    if (id) removeMenu(db.navigation, id)
    return null
  }

  if (path === '/api/v1/system/depts' && method === 'GET') return db.depts
  if (path === '/api/v1/system/depts' && method === 'POST') { const id = nextId('d'); db.depts.push({ ...(body as object), id } as never); return id }
  if (method === 'PUT' && path.startsWith('/api/v1/system/depts/')) { const id = idFrom(path, 'depts'); const i = db.depts.findIndex(d => d.id === id); if (i >= 0) db.depts[i] = { ...db.depts[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/depts/')) { const id = idFrom(path, 'depts'); db.depts = db.depts.filter(d => d.id !== id); return null }

  if (path === '/api/v1/system/posts' && method === 'GET') return db.posts
  if (path === '/api/v1/system/posts' && method === 'POST') { const id = nextId('p'); db.posts.push({ ...(body as object), id } as never); return id }
  if (method === 'PUT' && path.startsWith('/api/v1/system/posts/')) { const id = idFrom(path, 'posts'); const i = db.posts.findIndex(p => p.id === id); if (i >= 0) db.posts[i] = { ...db.posts[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/posts/')) { const id = idFrom(path, 'posts'); db.posts = db.posts.filter(p => p.id !== id); return null }

  if (path === '/api/v1/system/dict/types' && method === 'GET') return db.dictTypes
  if (path === '/api/v1/system/dict/types' && method === 'POST') { const id = nextId('dt'); db.dictTypes.push({ ...(body as object), id } as never); return id }
  if (method === 'PUT' && path.startsWith('/api/v1/system/dict/types/')) { const id = idFrom(path, 'dict/types'); const i = db.dictTypes.findIndex(t => t.id === id); if (i >= 0) db.dictTypes[i] = { ...db.dictTypes[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/dict/types/')) { const id = idFrom(path, 'dict/types'); db.dictTypes = db.dictTypes.filter(t => t.id !== id); return null }

  const dictDataMatch = path.match(/^\/api\/v1\/system\/dict\/data\/([^/]+)$/)
  if (dictDataMatch && method === 'GET') return db.dictData.filter(d => d.typeCode === decodeURIComponent(dictDataMatch[1]))
  if (path === '/api/v1/system/dict/data' && method === 'POST') { const id = nextId('dd'); db.dictData.push({ ...(body as object), id } as never); return id }
  if (method === 'PUT' && path.startsWith('/api/v1/system/dict/data/')) { const id = idFrom(path, 'dict/data'); const i = db.dictData.findIndex(d => d.id === id); if (i >= 0) db.dictData[i] = { ...db.dictData[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/dict/data/')) { const id = idFrom(path, 'dict/data'); db.dictData = db.dictData.filter(d => d.id !== id); return null }

  if (path === '/api/v1/system/configs' && method === 'GET') return db.configs
  if (path === '/api/v1/system/configs' && method === 'POST') { const id = nextId('c'); db.configs.push({ ...(body as object), id } as never); return id }
  if (method === 'PUT' && path.startsWith('/api/v1/system/configs/') && !path.includes('/value/')) { const id = idFrom(path, 'configs'); const i = db.configs.findIndex(c => c.id === id); if (i >= 0) db.configs[i] = { ...db.configs[i], ...(body as object) }; return null }
  if (method === 'DELETE' && path.startsWith('/api/v1/system/configs/')) { const id = idFrom(path, 'configs'); db.configs = db.configs.filter(c => c.id !== id); return null }
  const configValueMatch = path.match(/^\/api\/v1\/system\/configs\/value\/(.+)$/)
  if (configValueMatch && method === 'GET') { const row = db.configs.find(c => c.configKey === decodeURIComponent(configValueMatch[1])); return row?.configValue ?? null }

  if (path === '/api/v1/system/oper-logs' && method === 'GET') return db.operLogs
  if (path === '/api/v1/system/login-logs' && method === 'GET') return db.loginLogs

  return undefined
}
