import { getDb } from '../db'
import { nextId } from '../ids'

function requireAuth() {
  if (!getDb().authenticated) throw new Error('未登录')
}

function parseBody(init?: RequestInit) {
  if (!init?.body) return undefined
  return JSON.parse(String(init.body))
}

function parseQuery(url: string) {
  const query = new URL(url, 'http://mock.local').searchParams
  return {
    page: Number(query.get('page') ?? 1),
    pageSize: Number(query.get('pageSize') ?? 10),
    title: query.get('title') ?? '',
    noticeType: query.get('noticeType'),
    status: query.get('status'),
    channel: query.get('channel') ?? ''
  }
}

function paginate<T>(items: T[], page: number, pageSize: number) {
  const start = (page - 1) * pageSize
  return { records: items.slice(start, start + pageSize), total: items.length }
}

function formatNow() {
  return new Date().toISOString().slice(0, 19).replace('T', ' ')
}

function getChannelOptions() {
  const db = getDb()
  const pushGroup = db.configGroups.find(item => item.groupCode === 'push')
  let pushConfig: Record<string, { tokenId?: string }> = {}
  try {
    pushConfig = JSON.parse(pushGroup?.configValue ?? '{}')
  } catch { pushConfig = {} }
  const emailGroup = db.configGroups.find(item => item.groupCode === 'email')
  let emailEnabled = false
  try {
    emailEnabled = JSON.parse(emailGroup?.configValue ?? '{}').enabled === true
  } catch { emailEnabled = false }

  return [
    { code: 'station', name: '站内信', enabled: true },
    { code: 'email', name: '邮件', enabled: emailEnabled },
    { code: 'dingtalk', name: '钉钉', enabled: Boolean(pushConfig.dingtalk?.tokenId) },
    { code: 'feishu', name: '飞书', enabled: Boolean(pushConfig.feishu?.tokenId) },
    { code: 'wechat_work', name: '企业微信', enabled: Boolean(pushConfig.wechat_work?.tokenId) }
  ]
}

function createSendLogs(noticeId: string, channels: string[]) {
  const db = getDb()
  const targetCount = db.users.length
  channels.forEach(channel => {
    const enabled = getChannelOptions().find(item => item.code === channel)?.enabled ?? channel === 'station'
    db.noticeSendLogs.unshift({
      id: nextId('sl'),
      noticeId,
      channel,
      status: enabled ? 1 : 2,
      targetCount,
      successCount: enabled ? targetCount : 0,
      errorMsg: enabled ? '' : '渠道未配置',
      sendTime: formatNow()
    })
  })
}

export function handleMessage(method: string, url: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const path = url.split('?')[0]
  const query = parseQuery(url)
  const body = parseBody(init)

  if (path === '/api/v1/notices/page' && method === 'GET') {
    let rows = [...db.notices]
    if (query.title) rows = rows.filter(item => item.title.includes(query.title))
    if (query.noticeType !== null && query.noticeType !== '') rows = rows.filter(item => item.noticeType === Number(query.noticeType))
    if (query.status !== null && query.status !== '') rows = rows.filter(item => item.status === Number(query.status))
    return paginate(rows, query.page, query.pageSize)
  }

  if (path === '/api/v1/notices/channels' && method === 'GET') return getChannelOptions()

  if (path === '/api/v1/notices' && method === 'POST') {
    const id = nextId('n')
    db.notices.unshift({
      id,
      title: String(body?.title ?? ''),
      content: String(body?.content ?? ''),
      noticeType: Number(body?.noticeType ?? 1),
      channels: body?.channels ?? ['station'],
      targetType: Number(body?.targetType ?? 3),
      targetIds: body?.targetIds ?? [],
      status: Number(body?.status ?? 0),
      createName: 'admin',
      createTime: formatNow()
    })
    if (Number(body?.status) === 1) createSendLogs(id, body?.channels ?? ['station'])
    return null
  }

  const noticeMatch = path.match(/^\/api\/v1\/notices\/([^/]+)(?:\/(publish|resend|send-logs|retry))?$/)
  if (noticeMatch?.[2] === 'publish' && method === 'POST') {
    const notice = db.notices.find(item => item.id === noticeMatch[1])
    if (!notice) throw new Error('通知不存在')
    notice.status = 1
    createSendLogs(notice.id, notice.channels ?? ['station'])
    return null
  }
  if (noticeMatch?.[2] === 'resend' && method === 'POST') {
    const notice = db.notices.find(item => item.id === noticeMatch[1])
    if (!notice) throw new Error('通知不存在')
    if (notice.status !== 1) throw new Error('仅已发布通知可再次推送')
    createSendLogs(notice.id, notice.channels ?? ['station'])
    return null
  }
  if (noticeMatch?.[2] === 'send-logs' && method === 'GET') {
    return db.noticeSendLogs.filter(item => item.noticeId === noticeMatch[1])
  }
  if (noticeMatch?.[2] === 'retry' && method === 'POST') {
    const log = db.noticeSendLogs.find(item => item.noticeId === noticeMatch[1] && item.channel === query.channel)
    if (log) {
      log.status = 1
      log.successCount = log.targetCount
      log.errorMsg = ''
      log.sendTime = formatNow()
    }
    return null
  }
  if (noticeMatch && !noticeMatch[2] && method === 'GET') {
    const notice = db.notices.find(item => item.id === noticeMatch[1])
    if (!notice) throw new Error('通知不存在')
    return notice
  }
  if (noticeMatch && !noticeMatch[2] && method === 'PUT') {
    const index = db.notices.findIndex(item => item.id === noticeMatch[1])
    if (index < 0) throw new Error('通知不存在')
    db.notices[index] = { ...db.notices[index], ...body, id: noticeMatch[1] }
    return null
  }
  if (noticeMatch && !noticeMatch[2] && method === 'DELETE') {
    db.notices = db.notices.filter(item => item.id !== noticeMatch[1])
    db.noticeSendLogs = db.noticeSendLogs.filter(item => item.noticeId !== noticeMatch[1])
    return null
  }

  if (path === '/api/v1/chat/users' && method === 'GET') return db.chatUsers

  const historyMatch = path.match(/^\/api\/v1\/chat\/history\/([^/]+)$/)
  if (historyMatch && method === 'GET') {
    const targetId = historyMatch[1]
    const rows = db.chatMessages.filter(item =>
      (item.senderId === 'u-1' && item.receiverId === targetId) ||
      (item.senderId === targetId && item.receiverId === 'u-1')
    )
    return paginate(rows, query.page, query.pageSize)
  }

  if (path === '/api/v1/chat/send' && method === 'POST') {
    const receiverId = String(body?.receiverId ?? '')
    const content = String(body?.content ?? '')
    const msg: typeof db.chatMessages[number] = {
      id: nextId('cm'),
      senderId: 'u-1',
      senderName: 'admin',
      receiverId,
      content,
      msgType: Number(body?.msgType ?? 1),
      sendTime: formatNow()
    }
    db.chatMessages.push(msg)
    const user = db.chatUsers.find(item => item.id === receiverId)
    if (user) {
      user.lastMessage = content
      user.lastMessageTime = msg.sendTime
    }
    return msg
  }

  if (path === '/api/v1/chat/groups' && method === 'GET') return db.chatGroups
  if (path === '/api/v1/chat/groups' && method === 'POST') {
    const id = nextId('g')
    const memberIds = Array.from(new Set(['u-1', ...(body?.memberIds ?? [])])) as string[]
    const group = {
      id,
      name: String(body?.name ?? '未命名群聊'),
      ownerId: 'u-1',
      ownerName: 'admin',
      memberCount: memberIds.length,
      memberIds,
      lastMessage: '',
      lastMessageTime: formatNow()
    }
    db.chatGroups.unshift(group)
    return group
  }

  const groupMsgMatch = path.match(/^\/api\/v1\/chat\/groups\/([^/]+)(?:\/(messages|message))?$/)
  if (groupMsgMatch?.[2] === 'messages' && method === 'GET') {
    const rows = db.chatGroupMessages.filter(item => item.groupId === groupMsgMatch[1])
    return paginate(rows, query.page, query.pageSize)
  }
  if (groupMsgMatch?.[2] === 'message' && method === 'POST') {
    const content = String(body?.content ?? '')
    const msg = {
      id: nextId('gm'),
      groupId: groupMsgMatch[1],
      senderId: 'u-1',
      senderName: 'admin',
      content,
      msgType: Number(body?.msgType ?? 1),
      sendTime: formatNow()
    }
    db.chatGroupMessages.push(msg)
    const group = db.chatGroups.find(item => item.id === groupMsgMatch[1])
    if (group) {
      group.lastMessage = content
      group.lastMessageTime = msg.sendTime
    }
    return msg
  }

  return undefined
}
