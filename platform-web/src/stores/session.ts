import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/client'
import type { PermissionGrant } from '@/types/permission'

export interface Session {
  authenticated: boolean
  user: { id: string; username: string; displayName: string; email?: string; phone?: string; avatar?: string }
  permissions: string[]
  grants?: PermissionGrant[]
}

export const useSessionStore = defineStore('session', () => {
  const session = ref<Session | null>(null)

  async function load() {
    const data = await api<Session>('/api/v1/session')
    if (!data?.authenticated || !data.user) {
      throw new Error('当前会话无效')
    }
    session.value = data
    return session.value
  }

  function reset() {
    session.value = null
  }

  return { session, load, reset }
})
