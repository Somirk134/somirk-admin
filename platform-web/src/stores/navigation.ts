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
    const raw = await api<NavigationItem[] | { data?: NavigationItem[] } | null>('/api/v1/navigation')
    const items = Array.isArray(raw)
      ? raw
      : Array.isArray((raw as { data?: NavigationItem[] } | null)?.data)
        ? (raw as { data: NavigationItem[] }).data
        : []
    tree.value = items.map(normalizeNavItem)
    if (force) {
      const { resetNavigationRoutes, ensureNavigationRoutes } = await import('@/router')
      resetNavigationRoutes()
      await ensureNavigationRoutes(tree.value)
    }
    loaded.value = true
    return tree.value
  }

  function normalizeNavItem(item: NavigationItem): NavigationItem {
    return {
      ...item,
      children: Array.isArray(item.children) ? item.children.map(normalizeNavItem) : []
    }
  }

  function reset() {
    tree.value = []
    loaded.value = false
  }

  const flat = () => flattenNavigation(tree.value)

  return { tree, loaded, load, reset, flat }
})
