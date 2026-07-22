import { getDb } from '../db'
import { nextId } from '../ids'

function requireAuth() {
  if (!getDb().authenticated) throw new Error('未登录')
}

function parseBody(init?: RequestInit) {
  if (!init?.body) return undefined
  return JSON.parse(String(init.body))
}

export function handleConfigGroup(method: string, path: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const body = parseBody(init)

  if (path === '/api/v1/config-groups' && method === 'GET') {
    return db.configGroups.map(g => ({ groupCode: g.groupCode, groupName: g.groupName }))
  }
  const getMatch = path.match(/^\/api\/v1\/config-groups\/([^/]+)$/)
  if (getMatch && method === 'GET') {
    const group = db.configGroups.find(g => g.groupCode === getMatch[1])
    if (!group) throw new Error('配置分组不存在')
    return { groupCode: group.groupCode, groupName: group.groupName, configValue: group.configValue }
  }
  if (getMatch && method === 'PUT') {
    const group = db.configGroups.find(g => g.groupCode === getMatch[1])
    if (!group) throw new Error('配置分组不存在')
    group.configValue = JSON.stringify(body)
    return null
  }
  if (path === '/api/v1/config-groups/refresh' && method === 'POST') return null
  if (path === '/api/v1/config-groups/test-email' && method === 'POST') {
    const emailGroup = db.configGroups.find(g => g.groupCode === 'email')
    if (!emailGroup) throw new Error('请先配置并保存邮件参数')
    const emailConfig = JSON.parse(emailGroup.configValue) as { enabled?: boolean; host?: string }
    if (!emailConfig.enabled) throw new Error('请先启用邮件配置后再测试')
    if (!emailConfig.host) throw new Error('请先填写 SMTP 服务器地址')
    return null
  }
  if (path === '/api/v1/config-groups/test-sms' && method === 'POST') {
    const phone = (body as { phone?: string })?.phone ?? ''
    db.smsLogs.unshift({ id: nextId('sms'), phone, content: String(Math.floor(100000 + Math.random() * 900000)), status: 1, createTime: new Date().toISOString().slice(0, 19).replace('T', ' '), provider: 'mock', resultMsg: '发送成功' })
    return null
  }
  if (path === '/api/v1/config-groups/sms-logs/recent' && method === 'GET') return db.smsLogs.slice(0, 5)
  if (path === '/api/v1/config-groups/generate-keys' && method === 'POST') {
    return { publicKey: 'MOCK_PUBLIC_KEY', privateKey: 'MOCK_PRIVATE_KEY', aesKey: 'MOCK_AES_KEY' }
  }
  if (path === '/api/v1/config-groups/test-payment' && method === 'POST') {
    return { orderNo: `MOCK${Date.now()}`, qrcode: '', payUrl: 'https://example.com/pay' }
  }
  const payMatch = path.match(/^\/api\/v1\/payments\/([^/]+)(?:\/(refund))?$/)
  if (payMatch && method === 'GET' && !payMatch[2]) {
    return {
      orderNo: decodeURIComponent(payMatch[1]),
      channel: 'mock',
      amountFen: 1,
      subject: 'Mock order',
      status: 'SUCCESS',
      providerTradeNo: 'MOCK-TRADE'
    }
  }
  if (payMatch?.[2] === 'refund' && method === 'POST') {
    return {
      orderNo: decodeURIComponent(payMatch[1]),
      channel: 'mock',
      amountFen: 1,
      subject: 'Mock order',
      status: 'REFUND',
      providerTradeNo: 'MOCK-TRADE'
    }
  }
  return undefined
}

export function handleFileConfig(method: string, path: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const body = parseBody(init)
  if (path === '/api/v1/file-configs' && method === 'GET') return db.fileConfigs
  if (path === '/api/v1/file-configs' && method === 'POST') { const id = nextId('fc'); db.fileConfigs.push({ ...body, id, master: false }); return id }
  const m = path.match(/^\/api\/v1\/file-configs\/([^/]+)(?:\/(master|test))?$/)
  if (m?.[2] === 'master' && method === 'POST') { db.fileConfigs.forEach(c => { c.master = c.id === m[1] }); return null }
  if (m?.[2] === 'test' && method === 'POST') return { success: true, message: '连接成功（Mock）' }
  if (m && !m[2] && method === 'PUT') { const i = db.fileConfigs.findIndex(c => c.id === m[1]); if (i >= 0) db.fileConfigs[i] = { ...db.fileConfigs[i], ...body }; return null }
  if (m && !m[2] && method === 'DELETE') { db.fileConfigs = db.fileConfigs.filter(c => c.id !== m[1]); return null }
  return undefined
}

export function handleFiles(method: string, path: string) {
  requireAuth()
  const db = getDb()
  if (path === '/api/v1/files' && method === 'GET') return db.files
  const m = path.match(/^\/api\/v1\/files\/([^/]+)$/)
  if (m && method === 'DELETE') { db.files = db.files.filter(f => f.id !== m[1]); return null }
  return undefined
}

export function handleMonitor(method: string, path: string) {
  requireAuth()
  if (path === '/api/v1/monitor/online' && method === 'GET') {
    return [
      { id: 's-1', username: 'admin', ip: '127.0.0.1', loginTime: '2026-07-20 09:00:00' },
      { id: 's-2', username: 'demo', ip: '192.168.1.8', loginTime: '2026-07-20 08:30:00' }
    ]
  }
  if (path === '/api/v1/monitor/status' && method === 'GET') {
    return { cpu: 23, memory: 58, disk: 41, jvm: 512 }
  }
  return undefined
}
