import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { RouteLocationNormalized } from 'vue-router'

export interface TabItem {
  path: string
  title: string
  name?: string
  affix?: boolean
}

const HOME_TAB: TabItem = { path: '/', title: '首页', name: 'nav-dashboard', affix: true }

const AUTH_FREE_PATHS = new Set(['/login', '/register'])

export const useTabsStore = defineStore('tabs', () => {
  const tabs = ref<TabItem[]>([{ ...HOME_TAB }])
  const activeTab = ref(HOME_TAB.path)

  function addTab(route: RouteLocationNormalized) {
    if (AUTH_FREE_PATHS.has(route.path) || route.path.startsWith('/redirect')) return

    const title = (route.meta?.title as string) || '未命名'
    const path = route.path || '/'
    const exists = tabs.value.find(tab => tab.path === path)
    if (!exists) {
      tabs.value.push({
        path,
        title,
        name: route.name as string | undefined
      })
    } else if (title && exists.title !== title) {
      exists.title = title
    }
    activeTab.value = path
  }

  function closeTab(path: string): string | null {
    const tab = tabs.value.find(item => item.path === path)
    if (tab?.affix) return null

    const index = tabs.value.findIndex(item => item.path === path)
    if (index === -1) return null

    tabs.value.splice(index, 1)

    if (activeTab.value === path) {
      const next = tabs.value[index] || tabs.value[index - 1]
      activeTab.value = next?.path || HOME_TAB.path
      return activeTab.value
    }
    return null
  }

  function closeOtherTabs(path: string) {
    tabs.value = tabs.value.filter(tab => tab.affix || tab.path === path)
    activeTab.value = path
  }

  function closeLeftTabs(path: string) {
    const index = tabs.value.findIndex(tab => tab.path === path)
    if (index <= 0) return
    tabs.value = tabs.value.filter((tab, i) => tab.affix || i >= index)
  }

  function closeRightTabs(path: string) {
    const index = tabs.value.findIndex(tab => tab.path === path)
    if (index === -1) return
    tabs.value = tabs.value.filter((tab, i) => tab.affix || i <= index)
  }

  function closeAllTabs(): string {
    tabs.value = tabs.value.filter(tab => tab.affix)
    activeTab.value = HOME_TAB.path
    return HOME_TAB.path
  }

  function reset() {
    tabs.value = [{ ...HOME_TAB }]
    activeTab.value = HOME_TAB.path
  }

  return {
    tabs,
    activeTab,
    addTab,
    closeTab,
    closeOtherTabs,
    closeLeftTabs,
    closeRightTabs,
    closeAllTabs,
    reset
  }
})
