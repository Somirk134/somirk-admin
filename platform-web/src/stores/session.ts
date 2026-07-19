import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/client'
import type { PermissionGrant } from '@/types/permission'

export interface Session {
  authenticated: boolean
  user: { id: string; username: string; displayName: string; email?: string }
  tenantId: string
  permissions: string[]
  grants?: PermissionGrant[]
  tenants: Array<{ id: string; name: string; code: string }>
}

export const useSessionStore = defineStore('session', () => {
  const session = ref<Session | null>(null)

  async function load() {
    session.value = await api<Session>('/api/v1/session')
    return session.value
  }

  return { session, load }
})
