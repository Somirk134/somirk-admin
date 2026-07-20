import { getDb } from '../db'
import { nextId } from '../ids'
import type { LoginLogItem, OperLogItem } from '@/api/monitor'

function requireAuth() {
  if (!getDb().authenticated) throw new Error('未登录')
}

function parseQuery(url: string) {
  const query = new URL(url, 'http://mock.local').searchParams
  return {
    page: Number(query.get('page') ?? 1),
    pageSize: Number(query.get('pageSize') ?? 10),
    name: query.get('name') ?? '',
    title: query.get('title') ?? '',
    operName: query.get('operName') ?? '',
    username: query.get('username') ?? '',
    status: query.get('status'),
    path: query.get('path') ?? '',
    method: query.get('method') ?? '',
    jobName: query.get('jobName') ?? '',
    jobGroup: query.get('jobGroup') ?? '',
    pattern: query.get('pattern') ?? '*',
    key: query.get('key') ?? '',
    apiPath: query.get('apiPath') ?? '',
    success: query.get('success'),
    startTime: query.get('startTime') ?? '',
    endTime: query.get('endTime') ?? '',
    startDate: query.get('startDate') ?? '',
    endDate: query.get('endDate') ?? '',
    groupId: query.get('groupId') ?? '',
    fileCategory: query.get('fileCategory') ?? '',
    originalName: query.get('originalName') ?? ''
  }
}

function parseBody(init?: RequestInit) {
  if (!init?.body) return undefined
  if (typeof FormData !== 'undefined' && init.body instanceof FormData) return undefined
  try {
    return JSON.parse(String(init.body))
  } catch {
    return undefined
  }
}

function computeApiStatistics(records: typeof import('../seed').seedApiAccessRecords) {
  const dailyStats: Record<string, { total: number; success: number; fail: number }> = {}
  const methodCount: Record<string, number> = {}
  const pathCount: Record<string, number> = {}
  let successCount = 0
  let failCount = 0

  records.forEach(record => {
    const day = record.startTime.slice(0, 10)
    if (!dailyStats[day]) dailyStats[day] = { total: 0, success: 0, fail: 0 }
    dailyStats[day].total += 1
    if (record.success === 1) {
      successCount += 1
      dailyStats[day].success += 1
    } else {
      failCount += 1
      dailyStats[day].fail += 1
    }
    methodCount[record.method] = (methodCount[record.method] ?? 0) + 1
    pathCount[record.apiPath] = (pathCount[record.apiPath] ?? 0) + 1
  })

  const topPaths = Object.entries(pathCount)
    .map(([apiPath, count]) => ({ apiPath, count }))
    .sort((a, b) => b.count - a.count)
    .slice(0, 10)

  return {
    totalCount: records.length,
    successCount,
    failCount,
    dailyStats,
    topPaths,
    methodCount
  }
}

function paginate<T>(items: T[], page: number, pageSize: number) {
  const start = (page - 1) * pageSize
  return {
    records: items.slice(start, start + pageSize),
    total: items.length
  }
}

export function handleMonitorLogs(method: string, url: string) {
  requireAuth()
  const db = getDb()
  const path = url.split('?')[0]
  const query = parseQuery(url)

  if (path === '/api/v1/monitor/oper-logs' && method === 'GET') {
    let rows = db.operLogItems as OperLogItem[]
    if (query.title) rows = rows.filter(item => item.title.includes(query.title))
    if (query.operName) rows = rows.filter(item => item.operName.includes(query.operName))
    if (query.status !== null && query.status !== '') rows = rows.filter(item => item.status === Number(query.status))
    return paginate(rows, query.page, query.pageSize)
  }
  if (path === '/api/v1/monitor/oper-logs' && method === 'DELETE') {
    db.operLogItems = []
    return null
  }
  const operDelete = path.match(/^\/api\/v1\/monitor\/oper-logs\/([^/]+)$/)
  if (operDelete && method === 'DELETE') {
    db.operLogItems = db.operLogItems.filter(item => item.id !== operDelete[1])
    return null
  }

  if (path === '/api/v1/monitor/login-logs' && method === 'GET') {
    let rows = db.loginLogItems as LoginLogItem[]
    if (query.username) rows = rows.filter(item => item.username.includes(query.username))
    if (query.status !== null && query.status !== '') rows = rows.filter(item => item.status === Number(query.status))
    return paginate(rows, query.page, query.pageSize)
  }
  if (path === '/api/v1/monitor/login-logs' && method === 'DELETE') {
    db.loginLogItems = []
    return null
  }
  const loginDelete = path.match(/^\/api\/v1\/monitor\/login-logs\/([^/]+)$/)
  if (loginDelete && method === 'DELETE') {
    db.loginLogItems = db.loginLogItems.filter(item => item.id !== loginDelete[1])
    return null
  }

  return undefined
}

export function handleMonitorExtra(method: string, url: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const path = url.split('?')[0]
  const query = parseQuery(url)
  const body = parseBody(init)

  if (path === '/api/v1/monitor/online' && method === 'GET') {
    return db.onlineUsers
  }
  const kick = path.match(/^\/api\/v1\/monitor\/online\/([^/]+)$/)
  if (kick && method === 'DELETE') {
    db.onlineUsers = db.onlineUsers.filter(item => item.tokenId !== kick[1] && item.tokenValue !== kick[1])
    return null
  }

  if (path === '/api/v1/monitor/jobs/page' && method === 'GET') {
    let rows = [...db.jobs]
    if (query.jobName) rows = rows.filter(item => item.jobName.includes(query.jobName))
    if (query.jobGroup) rows = rows.filter(item => item.jobGroup.includes(query.jobGroup))
    if (query.status !== null && query.status !== '') rows = rows.filter(item => item.status === Number(query.status))
    return paginate(rows, query.page, query.pageSize)
  }
  if (path === '/api/v1/monitor/jobs' && method === 'POST') {
    const id = nextId('job')
    db.jobs.push({
      ...body,
      id,
      createTime: new Date().toISOString().slice(0, 19).replace('T', ' ')
    })
    return null
  }
  const jobMatch = path.match(/^\/api\/v1\/monitor\/jobs\/([^/]+)(?:\/(status|run))?$/)
  if (jobMatch?.[2] === 'status' && method === 'PUT') {
    const job = db.jobs.find(item => item.id === jobMatch[1])
    if (job) job.status = Number(body?.status ?? job.status)
    return null
  }
  if (jobMatch?.[2] === 'run' && method === 'POST') {
    const job = db.jobs.find(item => item.id === jobMatch[1])
    if (job) {
      db.jobLogs.unshift({
        id: nextId('jl'),
        jobName: job.jobName,
        jobGroup: job.jobGroup,
        invokeTarget: job.invokeTarget,
        jobMessage: '手动执行成功',
        status: 0,
        exceptionInfo: '',
        startTime: new Date().toISOString().slice(0, 19).replace('T', ' '),
        stopTime: new Date().toISOString().slice(0, 19).replace('T', ' ')
      })
    }
    return null
  }
  if (jobMatch && !jobMatch[2] && method === 'PUT') {
    const index = db.jobs.findIndex(item => item.id === jobMatch[1])
    if (index >= 0) db.jobs[index] = { ...db.jobs[index], ...body, id: jobMatch[1] }
    return null
  }
  if (jobMatch && !jobMatch[2] && method === 'DELETE') {
    db.jobs = db.jobs.filter(item => item.id !== jobMatch[1])
    return null
  }

  if (path === '/api/v1/monitor/jobs/logs/page' && method === 'GET') {
    let rows = [...db.jobLogs]
    if (query.jobName) rows = rows.filter(item => item.jobName.includes(query.jobName))
    if (query.jobGroup) rows = rows.filter(item => item.jobGroup.includes(query.jobGroup))
    if (query.status !== null && query.status !== '') rows = rows.filter(item => item.status === Number(query.status))
    return paginate(rows, query.page, query.pageSize)
  }
  if (path === '/api/v1/monitor/jobs/logs/statistics' && method === 'GET') {
    const successCount = db.jobLogs.filter(item => item.status === 0).length
    const failCount = db.jobLogs.filter(item => item.status === 1).length
    const dailyMap: Record<string, { exec_date: string; success_count: number; fail_count: number }> = {}
    db.jobLogs.forEach(item => {
      const exec_date = item.startTime.slice(0, 10)
      if (!dailyMap[exec_date]) dailyMap[exec_date] = { exec_date, success_count: 0, fail_count: 0 }
      if (item.status === 0) dailyMap[exec_date].success_count += 1
      else dailyMap[exec_date].fail_count += 1
    })
    return {
      totalCount: db.jobLogs.length + 120,
      successCount: successCount + 112,
      failCount: failCount + 6,
      dailyStats: Object.values(dailyMap).sort((a, b) => a.exec_date.localeCompare(b.exec_date))
    }
  }

  if (path === '/api/v1/monitor/cache/stats' && method === 'GET') {
    const jitter = () => Math.round((Math.random() - 0.5) * 10)
    return {
      usedMemory: 128 + jitter(),
      maxMemory: 256,
      ops: 120 + jitter(),
      hitRate: 0.964 + Math.random() * 0.02,
      connectedClients: 12 + (jitter() > 0 ? 1 : 0)
    }
  }
  if (path === '/api/v1/monitor/cache/keys' && method === 'GET') {
    const pattern = query.pattern || '*'
    if (pattern === '*' || !pattern) return db.cacheKeys
    const keyword = pattern.replace(/\*/g, '')
    return db.cacheKeys.filter(key => key.includes(keyword))
  }
  if (path === '/api/v1/monitor/cache/value' && method === 'GET') {
    const detail = db.cacheValues[query.key]
    if (!detail) throw new Error('缓存键不存在')
    return detail
  }
  if (path === '/api/v1/monitor/cache' && method === 'DELETE') {
    db.cacheKeys = db.cacheKeys.filter(key => key !== query.key)
    delete db.cacheValues[query.key]
    return null
  }

  if (path === '/api/v1/monitor/server/info' && method === 'GET') {
    const load = 0.2 + Math.random() * 0.15
    const heapUsed = 480 + Math.round(Math.random() * 80)
    return {
      ...db.serverInfo,
      cpu: { ...db.serverInfo.cpu, systemLoadAverage: Number(load.toFixed(2)) },
      memory: { ...db.serverInfo.memory, heapUsed: `${heapUsed} MB` }
    }
  }

  if (!Array.isArray(db.managedServers)) db.managedServers = []

  if (path === '/api/v1/monitor/server-manager/page' && method === 'GET') {
    let rows = [...db.managedServers]
    if (query.name) rows = rows.filter(item => item.name.includes(query.name))
    if (query.status !== null && query.status !== '') rows = rows.filter(item => item.status === Number(query.status))
    rows = rows.map(({ password, privateKey, passphrase, ...rest }) => rest)
    return paginate(rows, query.page, query.pageSize)
  }
  if (path === '/api/v1/monitor/server-manager' && method === 'POST') {
    const id = nextId('srv')
    db.managedServers.push({
      id,
      name: String(body?.name ?? ''),
      host: String(body?.host ?? ''),
      port: Number(body?.port ?? 22),
      username: String(body?.username ?? 'root'),
      authType: Number(body?.authType ?? 1),
      password: body?.password ? String(body.password) : undefined,
      privateKey: body?.privateKey ? String(body.privateKey) : undefined,
      passphrase: body?.passphrase ? String(body.passphrase) : undefined,
      description: body?.description ? String(body.description) : '',
      status: Number(body?.status ?? 1),
      sort: Number(body?.sort ?? 0),
      lastConnectTime: null,
      createdAt: new Date().toISOString().slice(0, 19).replace('T', ' ')
    })
    return id
  }
  const serverMatch = path.match(/^\/api\/v1\/monitor\/server-manager\/([^/]+)$/)
  if (serverMatch && method === 'PUT') {
    const row = db.managedServers.find(item => item.id === serverMatch[1])
    if (!row) throw new Error('服务器不存在')
    Object.assign(row, {
      name: String(body?.name ?? row.name),
      host: String(body?.host ?? row.host),
      port: Number(body?.port ?? row.port),
      username: String(body?.username ?? row.username),
      authType: Number(body?.authType ?? row.authType),
      description: body?.description != null ? String(body.description) : row.description,
      status: Number(body?.status ?? row.status),
      sort: Number(body?.sort ?? row.sort)
    })
    if (body?.password) row.password = String(body.password)
    if (body?.privateKey) row.privateKey = String(body.privateKey)
    if (body?.passphrase) row.passphrase = String(body.passphrase)
    return null
  }
  if (serverMatch && method === 'DELETE') {
    db.managedServers = db.managedServers.filter(item => item.id !== serverMatch[1])
    return null
  }
  if (path.startsWith('/api/v1/monitor/server-manager/test/') && method === 'POST') {
    const id = path.split('/').pop()
    const row = db.managedServers.find(item => item.id === id)
    if (!row) throw new Error('服务器不存在')
    row.lastConnectTime = new Date().toISOString().slice(0, 19).replace('T', ' ')
    return true
  }
  if (path === '/api/v1/monitor/server-manager/test' && method === 'POST') {
    return Boolean(body?.host && body?.username)
  }

  if (path === '/api/v1/monitor/api-access/page' && method === 'GET') {
    let records = [...db.apiAccessRecords]
    if (query.apiPath) records = records.filter(item => item.apiPath.includes(query.apiPath))
    if (query.method) records = records.filter(item => item.method === query.method)
    if (query.success !== null && query.success !== '') records = records.filter(item => item.success === Number(query.success))
    if (query.startTime) records = records.filter(item => item.startTime >= query.startTime)
    if (query.endTime) records = records.filter(item => item.startTime <= query.endTime)
    return paginate(records, query.page, query.pageSize)
  }
  if (path === '/api/v1/monitor/api-access/statistics' && method === 'GET') {
    let records = [...db.apiAccessRecords]
    if (query.startDate) records = records.filter(item => item.startTime.slice(0, 10) >= query.startDate)
    if (query.endDate) records = records.filter(item => item.startTime.slice(0, 10) <= query.endDate)
    return computeApiStatistics(records)
  }

  if (path === '/api/v1/monitor/status' && method === 'GET') {
    const heapUsed = parseInt(db.serverInfo.memory.heapUsed.replace(/[^\d]/g, '') || '0', 10)
    const heapMax = parseInt(db.serverInfo.memory.heapMax.replace(/[^\d]/g, '') || '1', 10)
    const diskPercent = parseFloat(db.serverInfo.disks[0]?.usedPercent || '0')
    return {
      cpu: Math.round(db.serverInfo.cpu.systemLoadAverage * 100),
      memory: heapMax > 0 ? Math.round((heapUsed / heapMax) * 100) : 0,
      disk: Math.round(diskPercent),
      jvm: heapUsed
    }
  }

  return undefined
}

export function handleFileExtras(method: string, url: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const body = parseBody(init)
  const query = parseQuery(url)
  const path = url.split('?')[0]

  function syncGroupCounts() {
    db.fileGroups = db.fileGroups.map(group => ({
      ...group,
      fileCount: db.files.filter(file => file.groupId === group.id).length
    }))
  }

  function ungroupedCount() {
    return db.files.filter(file => !file.groupId).length
  }

  function matchCategory(mimeType: string | undefined, category?: string) {
    if (!category || category === 'all') return true
    const type = mimeType ?? ''
    if (category === 'image') return type.startsWith('image/')
    if (category === 'video') return type.startsWith('video/')
    return !type.startsWith('image/') && !type.startsWith('video/')
  }

  function filterFiles() {
    let rows = [...db.files]
    if (query.groupId === 'ungrouped') rows = rows.filter(file => !file.groupId)
    else if (query.groupId && query.groupId !== 'all') rows = rows.filter(file => file.groupId === query.groupId)
    if (query.fileCategory) rows = rows.filter(file => matchCategory(file.mimeType, query.fileCategory))
    if (query.originalName) rows = rows.filter(file => file.name.includes(query.originalName))
    return rows
  }

  function formatNow() {
    return new Date().toISOString().slice(0, 19).replace('T', ' ')
  }

  if (path === '/api/v1/file-groups' && method === 'GET') {
    syncGroupCounts()
    return { groups: db.fileGroups, ungroupedCount: ungroupedCount() }
  }
  if (path === '/api/v1/file-groups' && method === 'POST') {
    const name = String(body?.name ?? '').trim()
    if (!name) throw new Error('分组名称不能为空')
    if (db.fileGroups.some(group => group.name === name)) throw new Error('分组名称已存在')
    const id = nextId('fg')
    db.fileGroups.push({ id, name, fileCount: 0 })
    return id
  }
  const groupMatch = path.match(/^\/api\/v1\/file-groups\/([^/]+)$/)
  if (groupMatch && method === 'PUT') {
    const name = String(body?.name ?? '').trim()
    if (!name) throw new Error('分组名称不能为空')
    const group = db.fileGroups.find(item => item.id === groupMatch[1])
    if (!group) throw new Error('分组不存在')
    group.name = name
    return null
  }
  if (groupMatch && method === 'DELETE') {
    const groupId = groupMatch[1]
    db.fileGroups = db.fileGroups.filter(item => item.id !== groupId)
    db.files = db.files.map(file => (file.groupId === groupId ? { ...file, groupId: undefined } : file))
    return null
  }

  if (path === '/api/v1/files/page' && method === 'GET') {
    const rows = filterFiles()
    return paginate(rows, query.page, query.pageSize)
  }
  if (path === '/api/v1/files' && method === 'GET') return db.files
  if (path === '/api/v1/files/batch-delete' && method === 'POST') {
    const ids: string[] = body?.ids ?? []
    db.files = db.files.filter(file => !ids.includes(file.id))
    syncGroupCounts()
    return null
  }
  if (path === '/api/v1/files/move' && method === 'POST') {
    const ids: string[] = body?.ids ?? []
    const groupId = body?.groupId ? String(body.groupId) : undefined
    db.files = db.files.map(file => (ids.includes(file.id) ? { ...file, groupId } : file))
    syncGroupCounts()
    return null
  }
  const renameMatch = path.match(/^\/api\/v1\/files\/([^/]+)\/rename$/)
  if (renameMatch && method === 'PUT') {
    const file = db.files.find(item => item.id === renameMatch[1])
    if (!file) throw new Error('文件不存在')
    file.name = String(body?.name ?? file.name)
    return null
  }
  if (path === '/api/v1/files/upload' && method === 'POST') {
    let name = '未命名文件'
    let size = 0
    let mimeType = 'application/octet-stream'
    let groupId: string | undefined
    if (typeof FormData !== 'undefined' && init?.body instanceof FormData) {
      const file = init.body.get('file')
      if (file instanceof File) {
        name = file.name
        size = file.size
        mimeType = file.type || mimeType
      }
      const gid = init.body.get('groupId')
      if (typeof gid === 'string' && gid) groupId = gid
    } else {
      name = String(body?.name ?? name)
      size = Number(body?.size ?? 0)
      mimeType = String(body?.mimeType ?? mimeType)
      groupId = body?.groupId ? String(body.groupId) : undefined
    }
    const id = nextId('f')
    const url = mimeType.startsWith('image/') ? `https://picsum.photos/seed/${id}/320` : (mimeType.startsWith('video/') ? '#' : '#')
    db.files.unshift({
      id,
      name,
      url,
      size,
      storageType: 'local',
      createdAt: formatNow(),
      groupId,
      mimeType
    })
    syncGroupCounts()
    return { id, url }
  }
  const remove = path.match(/^\/api\/v1\/files\/([^/]+)$/)
  if (remove && method === 'DELETE') {
    db.files = db.files.filter(file => file.id !== remove[1])
    syncGroupCounts()
    return null
  }
  return undefined
}
