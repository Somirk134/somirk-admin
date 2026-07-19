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

export interface DictType {
  id: string
  code: string
  name: string
  status: string
  remark: string | null
}

export interface DictData {
  id: string
  typeCode: string
  label: string
  value: string
  sort: number
  status: string
  remark: string | null
}

export interface SystemConfig {
  id: string
  configKey: string
  configValue: string
  name: string
  remark: string | null
}

export interface OperLog {
  id: string
  userId: string | null
  username: string | null
  module: string
  action: string
  requestMethod: string
  requestUri: string
  ip: string | null
  status: string
  errorMsg: string | null
  durationMs: number
  createdAt: string
}

export interface LoginLog {
  id: string
  username: string
  ip: string | null
  status: string
  message: string | null
  createdAt: string
}

const jsonHeaders = { 'Content-Type': 'application/json' }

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
  deleteDept: (id: string) => api<void>(`/api/v1/system/depts/${id}`, { method: 'DELETE' }),
  dictTypes: () => api<DictType[]>('/api/v1/system/dict/types'),
  createDictType: (body: Record<string, unknown>) => api<string>('/api/v1/system/dict/types', { method: 'POST', headers: jsonHeaders, body: JSON.stringify(body) }),
  updateDictType: (id: string, body: Record<string, unknown>) => api<void>(`/api/v1/system/dict/types/${id}`, { method: 'PUT', headers: jsonHeaders, body: JSON.stringify(body) }),
  deleteDictType: (id: string) => api<void>(`/api/v1/system/dict/types/${id}`, { method: 'DELETE' }),
  dictData: (typeCode: string) => api<DictData[]>(`/api/v1/system/dict/data/${typeCode}`),
  createDictData: (body: Record<string, unknown>) => api<string>('/api/v1/system/dict/data', { method: 'POST', headers: jsonHeaders, body: JSON.stringify(body) }),
  updateDictData: (id: string, body: Record<string, unknown>) => api<void>(`/api/v1/system/dict/data/${id}`, { method: 'PUT', headers: jsonHeaders, body: JSON.stringify(body) }),
  deleteDictData: (id: string) => api<void>(`/api/v1/system/dict/data/${id}`, { method: 'DELETE' }),
  configs: () => api<SystemConfig[]>('/api/v1/system/configs'),
  configValue: (key: string) => api<string | null>(`/api/v1/system/configs/value/${encodeURIComponent(key)}`),
  createConfig: (body: Record<string, unknown>) => api<string>('/api/v1/system/configs', { method: 'POST', headers: jsonHeaders, body: JSON.stringify(body) }),
  updateConfig: (id: string, body: Record<string, unknown>) => api<void>(`/api/v1/system/configs/${id}`, { method: 'PUT', headers: jsonHeaders, body: JSON.stringify(body) }),
  deleteConfig: (id: string) => api<void>(`/api/v1/system/configs/${id}`, { method: 'DELETE' }),
  operLogs: () => api<OperLog[]>('/api/v1/system/oper-logs'),
  loginLogs: () => api<LoginLog[]>('/api/v1/system/login-logs')
}
