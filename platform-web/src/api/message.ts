import { api } from './client'

export interface PageResult<T> {
  records: T[]
  total: number
}

export interface SysNotice {
  id?: string
  title: string
  content: string
  noticeType: number
  channels?: string[]
  targetType?: number
  targetIds?: string[]
  status: number
  createName?: string
  createTime?: string
}

export interface NoticeChannelOption {
  code: string
  name: string
  enabled: boolean
}

export interface NoticeSendLog {
  id?: string
  noticeId: string
  channel: string
  status: number
  targetCount: number
  successCount: number
  errorMsg?: string
  sendTime: string
}

export interface ChatUser {
  id: string
  username: string
  nickname: string
  avatar?: string
  lastMessage?: string
  lastMessageTime?: string
  isBlocked?: boolean
  online?: boolean
}

export interface ChatMessage {
  id?: string
  senderId: string
  senderName?: string
  senderAvatar?: string
  receiverId?: string
  content: string
  msgType: number
  sendTime?: string
}

export interface ChatGroup {
  id?: string
  name: string
  ownerId: string
  ownerName?: string
  memberCount?: number
  lastMessage?: string
  lastMessageTime?: string
}

export interface ChatGroupMessage {
  id?: string
  groupId: string
  senderId: string
  senderName?: string
  senderAvatar?: string
  content: string
  msgType: number
  sendTime?: string
}

export interface ChatGroupMember {
  userId: string
  username: string
  nickname: string
  avatar?: string
  role: number
  owner: boolean
}

function query(params: Record<string, string | number | undefined | null>) {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
  })
  const qs = search.toString()
  return qs ? `?${qs}` : ''
}

export interface NoticeInbox {
  id: string
  noticeId: string
  title: string
  content: string
  noticeType: number
  isRead: number
  createTime: string
  readTime?: string
}

export const noticeApi = {
  page: (params: { page?: number; pageSize?: number; title?: string; noticeType?: number | null; status?: number | null }) =>
    api<PageResult<SysNotice>>(`/api/v1/notices/page${query(params)}`),
  myInbox: (params: { page?: number; pageSize?: number }) =>
    api<PageResult<NoticeInbox>>(`/api/v1/notices/my${query(params)}`),
  unreadCount: () => api<number>('/api/v1/notices/my/unread-count'),
  markRead: (inboxId: string) => api<void>(`/api/v1/notices/my/${inboxId}/read`, { method: 'POST' }),
  detail: (id: string) => api<SysNotice>(`/api/v1/notices/${id}`),
  create: (data: SysNotice) => api<void>('/api/v1/notices', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  update: (id: string, data: SysNotice) => api<void>(`/api/v1/notices/${id}`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  remove: (id: string) => api<void>(`/api/v1/notices/${id}`, { method: 'DELETE' }),
  publish: (id: string) => api<void>(`/api/v1/notices/${id}/publish`, { method: 'POST' }),
  resend: (id: string) => api<void>(`/api/v1/notices/${id}/resend`, { method: 'POST' }),
  channels: () => api<NoticeChannelOption[]>('/api/v1/notices/channels'),
  sendLogs: (id: string) => api<NoticeSendLog[]>(`/api/v1/notices/${id}/send-logs`),
  retry: (id: string, channel: string) => api<void>(`/api/v1/notices/${id}/retry${query({ channel })}`, { method: 'POST' })
}

export const chatApi = {
  users: () => api<ChatUser[]>('/api/v1/chat/users'),
  history: (targetId: string, params: { page?: number; pageSize?: number }) =>
    api<PageResult<ChatMessage>>(`/api/v1/chat/history/${targetId}${query(params)}`),
  send: (data: { receiverId: string; content: string; msgType?: number }) =>
    api<ChatMessage>('/api/v1/chat/send', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  groups: () => api<ChatGroup[]>('/api/v1/chat/groups'),
  createGroup: (data: { name: string; memberIds: string[] }) =>
    api<ChatGroup>('/api/v1/chat/groups', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  groupMessages: (groupId: string, params: { page?: number; pageSize?: number }) =>
    api<PageResult<ChatGroupMessage>>(`/api/v1/chat/groups/${groupId}/messages${query(params)}`),
  sendGroupMessage: (groupId: string, data: { content: string; msgType?: number }) =>
    api<ChatGroupMessage>(`/api/v1/chat/groups/${groupId}/message`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data) }),
  groupMembers: (groupId: string) => api<ChatGroupMember[]>(`/api/v1/chat/groups/${groupId}/members`),
  addGroupMembers: (groupId: string, memberIds: string[]) =>
    api<void>(`/api/v1/chat/groups/${groupId}/members`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ memberIds }) }),
  removeGroupMember: (groupId: string, userId: string) =>
    api<void>(`/api/v1/chat/groups/${groupId}/members/${userId}`, { method: 'DELETE' }),
  setGroupAdmin: (groupId: string, userId: string, admin = true) =>
    api<void>(`/api/v1/chat/groups/${groupId}/members/${userId}/admin${query({ admin: admin ? 1 : 0 })}`, { method: 'POST' })
}
