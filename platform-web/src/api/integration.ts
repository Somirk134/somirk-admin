import { api, type PageResult } from './client'

export interface ConfigGroupMeta {
  groupCode: string
  groupName: string
}

export interface ConfigGroupDetail extends ConfigGroupMeta {
  configValue: string
}

export const configGroupApi = {
  list: () => api<ConfigGroupMeta[]>('/api/v1/config-groups'),
  get: (code: string) => api<ConfigGroupDetail>('/api/v1/config-groups/' + code),
  save: (code: string, body: unknown) => api<void>('/api/v1/config-groups/' + code, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  refresh: () => api<void>('/api/v1/config-groups/refresh', { method: 'POST' }),
  testEmail: (email: string) => api<void>('/api/v1/config-groups/test-email', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email }) }),
  testSms: (phone: string) => api<void>('/api/v1/config-groups/test-sms', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ phone }) }),
  recentSmsLogs: () => api<Array<{ id: string; phone: string; content: string; status: number; createTime: string }>>('/api/v1/config-groups/sms-logs/recent'),
  generateKeys: () => api<{ publicKey: string; privateKey: string; aesKey: string }>('/api/v1/config-groups/generate-keys', { method: 'POST' }),
  testPayment: (type: string) => api<{ orderNo: string; qrcode: string; payUrl: string }>('/api/v1/config-groups/test-payment', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ type }) }),
  queryPayment: (orderNo: string) => api<{ orderNo: string; channel: string; amountFen: number; subject: string; status: string; providerTradeNo: string }>(`/api/v1/payments/${encodeURIComponent(orderNo)}`),
  refundPayment: (orderNo: string) => api<{ orderNo: string; channel: string; amountFen: number; subject: string; status: string; providerTradeNo: string }>(`/api/v1/payments/${encodeURIComponent(orderNo)}/refund`, { method: 'POST' })
}

export interface FileConfigItem {
  id: string
  name: string
  storageType: string
  master: boolean
  endpoint: string
  bucket: string
  accessKey: string
  secretKey: string
  region: string
  domain: string
  remark: string
}

export interface FileConfigSaveBody {
  name: string
  storageType: string
  endpoint?: string
  bucket?: string
  accessKey?: string
  secretKey?: string
  region?: string
  domain?: string
  remark?: string
}

export const fileConfigApi = {
  list: () => api<FileConfigItem[]>('/api/v1/file-configs'),
  create: (body: FileConfigSaveBody) => api<string>('/api/v1/file-configs', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  update: (id: string, body: Partial<FileConfigSaveBody>) => api<void>('/api/v1/file-configs/' + id, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  remove: (id: string) => api<void>('/api/v1/file-configs/' + id, { method: 'DELETE' }),
  setMaster: (id: string) => api<void>('/api/v1/file-configs/' + id + '/master', { method: 'POST' }),
  test: (id: string) => api<{ success: boolean; message: string }>('/api/v1/file-configs/' + id + '/test', { method: 'POST' })
}

export interface FileItem {
  id: string
  name: string
  url: string
  size: number
  storageType: string
  createdAt: string
  groupId?: string
  mimeType?: string
}

export interface FileGroupListResult {
  groups: FileGroupItem[]
  ungroupedCount: number
}

export interface FileGroupItem {
  id: string
  name: string
  fileCount?: number
}

export const fileApi = {
  list: () => api<FileItem[]>('/api/v1/files'),
  page: (params: {
    page?: number
    pageSize?: number
    groupId?: string | null
    fileCategory?: string
    originalName?: string
  }) => {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
    })
    const qs = search.toString()
    return api<PageResult<FileItem>>(`/api/v1/files/page${qs ? `?${qs}` : ''}`)
  },
  upload: (file: File, groupId?: string | null) => {
    const form = new FormData()
    form.append('file', file)
    if (groupId) form.append('groupId', groupId)
    return api<{ id: string; url: string }>('/api/v1/files/upload', {
      method: 'POST',
      body: form
    })
  },
  rename: (id: string, name: string) => api<void>(`/api/v1/files/${id}/rename`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name })
  }),
  remove: (id: string) => api<void>(`/api/v1/files/${id}`, { method: 'DELETE' }),
  removeBatch: (ids: string[]) => api<void>('/api/v1/files/batch-delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ids })
  }),
  moveToGroup: (ids: string[], groupId?: string | null) => api<void>('/api/v1/files/move', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ids, groupId: groupId ?? undefined })
  })
}

export const fileGroupApi = {
  list: () => api<FileGroupListResult>('/api/v1/file-groups'),
  create: (name: string) => api<string>('/api/v1/file-groups', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name }) }),
  update: (id: string, name: string) => api<void>(`/api/v1/file-groups/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name }) }),
  remove: (id: string) => api<void>(`/api/v1/file-groups/${id}`, { method: 'DELETE' })
}

