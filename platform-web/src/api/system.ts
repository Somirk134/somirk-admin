import { api } from '@/api/client'
import type { NavigationItem } from '@/types/navigation'

export interface SystemUser {
  id: string
  username: string
  displayName: string
  email: string
  status: string
  deptId: string | null
  deptName: string
  roleIds: string[]
}

export interface SystemRole {
  id: string
  code: string
  name: string
  builtIn: boolean
  memberCount: number
  permissionCodes: string[]
}

export interface SystemDept {
  id: string
  parentId: string | null
  name: string
  sort: number
  status: string
}

export const systemApi = {
  users: () => api<SystemUser[]>('/api/v1/system/users'),
  createUser: (body: Record<string, unknown>) => api<string>('/api/v1/system/users', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  updateUser: (id: string, body: Record<string, unknown>) => api<void>(`/api/v1/system/users/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  deleteUser: (id: string) => api<void>(`/api/v1/system/users/${id}`, { method: 'DELETE' }),
  roles: () => api<SystemRole[]>('/api/v1/system/roles'),
  permissions: () => api<string[]>('/api/v1/system/permissions'),
  createRole: (body: Record<string, unknown>) => api<string>('/api/v1/system/roles', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  updateRole: (id: string, body: Record<string, unknown>) => api<void>(`/api/v1/system/roles/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  deleteRole: (id: string) => api<void>(`/api/v1/system/roles/${id}`, { method: 'DELETE' }),
  menus: () => api<NavigationItem[]>('/api/v1/system/menus'),
  saveMenu: (body: Record<string, unknown>) => api<void>('/api/v1/system/menus', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  deleteMenu: (id: string) => api<void>(`/api/v1/system/menus/${id}`, { method: 'DELETE' }),
  depts: () => api<SystemDept[]>('/api/v1/system/depts'),
  createDept: (body: Record<string, unknown>) => api<string>('/api/v1/system/depts', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  updateDept: (id: string, body: Record<string, unknown>) => api<void>(`/api/v1/system/depts/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  deleteDept: (id: string) => api<void>(`/api/v1/system/depts/${id}`, { method: 'DELETE' })
}
