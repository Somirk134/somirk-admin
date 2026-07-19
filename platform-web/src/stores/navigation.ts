import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/client'
import type { NavigationItem } from '@/types/navigation'
import { flattenNavigation } from '@/router/dynamic'

export const useNavigationStore = defineStore('navigation', () => {
  const tree = ref<NavigationItem[]>([])
  const loaded = ref(false)

  async function load(force = false) {
    if (loaded.value && !force) return tree.value
    tree.value = await api<NavigationItem[]>('/api/v1/navigation')
    if (force) {
      const { resetNavigationRoutes, ensureNavigationRoutes } = await import('@/router')
      resetNavigationRoutes()
      await ensureNavigationRoutes(tree.value)
    }
    loaded.value = true
    return tree.value
  }

  function reset() {
    tree.value = []
    loaded.value = false
  }

  const flat = () => flattenNavigation(tree.value)

  return { tree, loaded, load, reset, flat }
})
