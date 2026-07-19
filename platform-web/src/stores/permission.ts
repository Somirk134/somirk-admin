import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { api } from '@/api/client'
import type { PermissionGrant, PermissionPayload } from '@/types/permission'

export const usePermissionStore = defineStore('permission', () => {
  const codes = ref<string[]>([])
  const grants = ref<PermissionGrant[]>([])
  const loaded = ref(false)

  async function load(force = false) {
    if (loaded.value && !force) return { permissions: codes.value, grants: grants.value }
    const payload = await api<PermissionPayload>('/api/v1/permissions/codes')
    codes.value = payload.permissions
    grants.value = payload.grants
    loaded.value = true
    return payload
  }

  function reset() {
    codes.value = []
    grants.value = []
    loaded.value = false
  }

  function can(permission: string) {
    return codes.value.includes(permission)
  }

  function canAny(...permissions: string[]) {
    return permissions.some(permission => can(permission))
  }

  function canAll(...permissions: string[]) {
    return permissions.every(permission => can(permission))
  }

  const actionCodes = computed(() => grants.value.filter(grant => grant.type === 'ACTION').map(grant => grant.code))

  return { codes, grants, loaded, load, reset, can, canAny, canAll, actionCodes }
})
