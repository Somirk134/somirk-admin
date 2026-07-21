import { getAuthToken, getAuthTokenName } from './auth-token'

export type MessageWsType = 'connected' | 'pong' | 'chat' | 'groupChat' | 'notice' | 'unread' | 'error'

export interface MessageWsEnvelope<T = unknown> {
  type: MessageWsType
  data: T
}

type MessageWsListener = (envelope: MessageWsEnvelope) => void

class MessageWebSocketClient {
  private socket: WebSocket | null = null
  private listeners = new Set<MessageWsListener>()
  private pingTimer: ReturnType<typeof setInterval> | null = null
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null
  private manualClose = false

  isConnected() {
    return this.socket?.readyState === WebSocket.OPEN
  }

  connect() {
    const token = getAuthToken()
    if (!token) return
    if (this.socket && (this.socket.readyState === WebSocket.OPEN || this.socket.readyState === WebSocket.CONNECTING)) {
      return
    }
    this.manualClose = false
    const tokenName = encodeURIComponent(getAuthTokenName())
    const tokenValue = encodeURIComponent(token)
    const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
    const url = `${protocol}//${location.host}/ws/message?${tokenName}=${tokenValue}`
    this.socket = new WebSocket(url)

    this.socket.onopen = () => {
      this.startHeartbeat()
    }

    this.socket.onmessage = (event) => {
      try {
        const envelope = JSON.parse(String(event.data)) as MessageWsEnvelope
        this.listeners.forEach(listener => listener(envelope))
      } catch {
        // ignore malformed payload
      }
    }

    this.socket.onclose = () => {
      this.stopHeartbeat()
      this.socket = null
      if (!this.manualClose) {
        this.scheduleReconnect()
      }
    }

    this.socket.onerror = () => {
      this.socket?.close()
    }
  }

  disconnect() {
    this.manualClose = true
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    this.socket?.close()
    this.socket = null
  }

  subscribe(listener: MessageWsListener) {
    this.listeners.add(listener)
    return () => this.listeners.delete(listener)
  }

  sendChat(receiverId: string, content: string, msgType = 1) {
    this.send({ type: 'chat', receiverId, content, msgType })
  }

  sendGroupChat(groupId: string, content: string, msgType = 1) {
    this.send({ type: 'groupChat', groupId, content, msgType })
  }

  private send(payload: Record<string, unknown>) {
    if (this.socket?.readyState !== WebSocket.OPEN) {
      this.connect()
    }
    if (this.socket?.readyState === WebSocket.OPEN) {
      this.socket.send(JSON.stringify(payload))
    }
  }

  private startHeartbeat() {
    this.stopHeartbeat()
    this.pingTimer = setInterval(() => {
      if (this.socket?.readyState === WebSocket.OPEN) {
        this.socket.send(JSON.stringify({ type: 'ping' }))
      }
    }, 30000)
  }

  private stopHeartbeat() {
    if (this.pingTimer) {
      clearInterval(this.pingTimer)
      this.pingTimer = null
    }
  }

  private scheduleReconnect() {
    if (this.reconnectTimer) return
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
    }, 3000)
  }
}

export const messageWs = new MessageWebSocketClient()
