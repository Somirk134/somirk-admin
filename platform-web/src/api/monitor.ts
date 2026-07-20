import { api } from './client'

export interface PageResult<T> {
  records: T[]
  total: number
}

export interface OperLogItem {
  id: string
  title: string
  businessType: number
  requestMethod: string
  operName: string
  operIp: string
  operUrl: string
  method: string
  operParam: string
  jsonResult: string
  status: number
  errorMsg: string | null
  costTime: number
  operTime: string
}

export interface LoginLogItem {
  id: string
  username: string
  operIp: string
  loginLocation: string
  browser: string
  os: string
  status: number
  msg: string
  loginTime: string
}

export interface OnlineUser {
  tokenId: string
  tokenValue?: string
  loginName?: string
  deptName?: string
  ipaddr?: string
  loginLocation?: string
  browser?: string
  os?: string
  status?: number
  loginTime: string
  lastAccessTime: string
}

export interface SysJob {
  id?: string
  jobName: string
  jobGroup: string
  invokeTarget: string
  cronExpression: string
  misfirePolicy: number
  concurrent: number
  status: number
  remark?: string
  createTime?: string
}

export interface SysJobLog {
  id?: string
  jobName: string
  jobGroup: string
  invokeTarget: string
  jobMessage: string
  status: number
  exceptionInfo: string
  startTime: string
  stopTime: string
}

export interface JobLogStatistics {
  totalCount: number
  successCount: number
  failCount: number
  dailyStats: Array<{ exec_date: string; success_count: number; fail_count: number }>
}

export interface CacheStats {
  usedMemory: number
  maxMemory: number
  ops: number
  hitRate: number
  connectedClients: number
}

export interface CacheValueDetail {
  type: string
  value: string
  ttl: number
}

export interface ServerCpuInfo {
  name: string
  arch: string
  availableProcessors: number
  systemLoadAverage: number
}

export interface ServerMemoryInfo {
  heapInit: string
  heapUsed: string
  heapMax: string
  nonHeapUsed: string
}

export interface ServerJvmInfo {
  name: string
  version: string
  startTime: string
  uptime: string
}

export interface ServerSysInfo {
  hostName: string
  hostAddress: string
  osName: string
  osVersion: string
}

export interface ServerDiskInfo {
  path: string
  total: string
  free: string
  usable: string
  usedPercent: string
}

export interface ServerInfo {
  cpu: ServerCpuInfo
  memory: ServerMemoryInfo
  jvm: ServerJvmInfo
  sys: ServerSysInfo
  disks: ServerDiskInfo[]
}

export interface ApiAccessLog {
  id?: string
  startTime?: string
  endTime?: string
  apiPath?: string
  method?: string
  statusCode?: number
  success?: number
  costTime?: number
  ip?: string
  userId?: number
}

export interface ApiAccessStatistics {
  totalCount: number
  successCount: number
  failCount: number
  dailyStats: Record<string, { total: number; success: number; fail: number }>
  topPaths: Array<{ apiPath: string; count: number }>
  methodCount: Record<string, number>
}

export interface ManagedServer {
  id: string
  name: string
  host: string
  port: number
  username: string
  authType: number
  description?: string | null
  status: number
  sort: number
  lastConnectTime?: string | null
  createdAt?: string | null
}

export interface ManagedServerSave {
  name: string
  host: string
  port: number
  username: string
  authType: number
  password?: string
  privateKey?: string
  passphrase?: string
  description?: string
  status: number
  sort: number
}

export interface ManagedServerTestParams {
  host: string
  port: number
  username: string
  authType: number
  password?: string
  privateKey?: string
  passphrase?: string
}

function query(params: Record<string, string | number | undefined | null>) {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
  })
  const qs = search.toString()
  return qs ? `?${qs}` : ''
}

export const monitorApi = {
  operLogs: (params: { page?: number; pageSize?: number; title?: string; operName?: string; status?: number | null }) =>
    api<PageResult<OperLogItem>>(`/api/v1/monitor/oper-logs${query(params)}`),
  cleanOperLogs: () => api<void>('/api/v1/monitor/oper-logs', { method: 'DELETE' }),
  deleteOperLog: (id: string) => api<void>(`/api/v1/monitor/oper-logs/${id}`, { method: 'DELETE' }),

  loginLogs: (params: { page?: number; pageSize?: number; username?: string; status?: number | null }) =>
    api<PageResult<LoginLogItem>>(`/api/v1/monitor/login-logs${query(params)}`),
  cleanLoginLogs: () => api<void>('/api/v1/monitor/login-logs', { method: 'DELETE' }),
  deleteLoginLog: (id: string) => api<void>(`/api/v1/monitor/login-logs/${id}`, { method: 'DELETE' }),

  onlineList: () => api<OnlineUser[]>('/api/v1/monitor/online'),
  kickOnline: (tokenId: string) => api<void>(`/api/v1/monitor/online/${tokenId}`, { method: 'DELETE' }),

  jobPage: (params: { page?: number; pageSize?: number; jobName?: string; jobGroup?: string; status?: number | null }) =>
    api<PageResult<SysJob>>(`/api/v1/monitor/jobs/page${query(params)}`),
  createJob: (data: SysJob) => api<void>('/api/v1/monitor/jobs', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  }),
  updateJob: (id: string, data: SysJob) => api<void>(`/api/v1/monitor/jobs/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
  }),
  deleteJob: (id: string) => api<void>(`/api/v1/monitor/jobs/${id}`, { method: 'DELETE' }),
  changeJobStatus: (id: string, status: number) =>
    api<void>(`/api/v1/monitor/jobs/${id}/status`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status })
    }),
  runJob: (id: string) => api<void>(`/api/v1/monitor/jobs/${id}/run`, { method: 'POST' }),
  jobLogPage: (params: { page?: number; pageSize?: number; jobName?: string; jobGroup?: string; status?: number | null }) =>
    api<PageResult<SysJobLog>>(`/api/v1/monitor/jobs/logs/page${query(params)}`),
  jobLogStatistics: () => api<JobLogStatistics>('/api/v1/monitor/jobs/logs/statistics'),

  cacheStats: () => api<CacheStats>('/api/v1/monitor/cache/stats'),
  cacheKeys: (pattern?: string) => api<string[]>(`/api/v1/monitor/cache/keys${query({ pattern })}`),
  cacheValue: (key: string) => api<CacheValueDetail>(`/api/v1/monitor/cache/value${query({ key })}`),
  deleteCache: (key: string) => api<void>(`/api/v1/monitor/cache${query({ key })}`, { method: 'DELETE' }),

  serverInfo: () => api<ServerInfo>('/api/v1/monitor/server/info'),

  serverManagerPage: (params: { page?: number; pageSize?: number; name?: string; status?: number | null }) =>
    api<PageResult<ManagedServer>>(`/api/v1/monitor/server-manager/page${query(params)}`),
  createManagedServer: (data: ManagedServerSave) =>
    api<string>('/api/v1/monitor/server-manager', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    }),
  updateManagedServer: (id: string, data: ManagedServerSave) =>
    api<void>(`/api/v1/monitor/server-manager/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    }),
  deleteManagedServer: (id: string) =>
    api<void>(`/api/v1/monitor/server-manager/${id}`, { method: 'DELETE' }),
  testManagedServer: (id: string) =>
    api<boolean>(`/api/v1/monitor/server-manager/test/${id}`, { method: 'POST' }),
  testManagedServerParams: (data: ManagedServerTestParams) =>
    api<boolean>('/api/v1/monitor/server-manager/test', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    }),

  apiAccessPage: (params: {
    page?: number
    pageSize?: number
    apiPath?: string
    method?: string
    success?: number | null
    startTime?: string
    endTime?: string
  }) => api<PageResult<ApiAccessLog>>(`/api/v1/monitor/api-access/page${query(params)}`),
  apiAccessStatistics: (params?: { startDate?: string; endDate?: string }) =>
    api<ApiAccessStatistics>(`/api/v1/monitor/api-access/statistics${query(params ?? {})}`)
}
