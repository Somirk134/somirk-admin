<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NDropdown, NIcon } from 'naive-ui'
import type { DropdownOption } from 'naive-ui'
import { CloseOutline } from '@vicons/ionicons5'
import { useTabsStore, type TabItem } from '@/stores/tabs'
import { useThemeStore } from '@/stores/theme'

const router = useRouter()
const route = useRoute()
const tabsStore = useTabsStore()
const themeStore = useThemeStore()
const scrollRef = ref<HTMLElement | null>(null)

function hexToRgba(hex: string, alpha: number) {
  const r = parseInt(hex.slice(1, 3), 16)
  const g = parseInt(hex.slice(3, 5), 16)
  const b = parseInt(hex.slice(5, 7), 16)
  return `rgba(${r}, ${g}, ${b}, ${alpha})`
}

function getColorBrightness(hex: string) {
  const r = parseInt(hex.slice(1, 3), 16)
  const g = parseInt(hex.slice(3, 5), 16)
  const b = parseInt(hex.slice(5, 7), 16)
  return (r * 299 + g * 587 + b * 114) / 1000
}

function lightenColor(hex: string, amount: number) {
  const r = Math.min(255, parseInt(hex.slice(1, 3), 16) + amount)
  const g = Math.min(255, parseInt(hex.slice(3, 5), 16) + amount)
  const b = Math.min(255, parseInt(hex.slice(5, 7), 16) + amount)
  return `#${r.toString(16).padStart(2, '0')}${g.toString(16).padStart(2, '0')}${b.toString(16).padStart(2, '0')}`
}

const activeTabStyle = computed(() => {
  const baseColor = themeStore.primaryColor
  let textColor = baseColor
  if (themeStore.isDark && getColorBrightness(baseColor) < 128) {
    textColor = lightenColor(baseColor, 100)
  }
  const bgAlpha = themeStore.isDark ? 0.2 : 0.1
  return {
    '--tab-active-color': textColor,
    '--tab-active-bg': hexToRgba(textColor, bgAlpha),
    '--tab-active-border': textColor
  }
})

const contextMenuVisible = ref(false)
const contextMenuX = ref(0)
const contextMenuY = ref(0)
const contextMenuTab = ref<TabItem | null>(null)

const contextMenuOptions = computed<DropdownOption[]>(() => {
  const tab = contextMenuTab.value
  if (!tab) return []
  return [
    { label: '刷新当前', key: 'refresh' },
    { label: '关闭当前', key: 'close', disabled: tab.affix },
    { type: 'divider', key: 'd1' },
    { label: '关闭左侧', key: 'closeLeft' },
    { label: '关闭右侧', key: 'closeRight' },
    { label: '关闭其他', key: 'closeOther' },
    { label: '关闭所有', key: 'closeAll' }
  ]
})

watch(
  () => route.fullPath,
  () => {
    tabsStore.addTab(route)
    nextTick(scrollToActiveTab)
  },
  { immediate: true }
)

function handleClick(tab: TabItem) {
  if (tab.path !== route.path) router.push(tab.path)
}

function handleClose(tab: TabItem) {
  const nextPath = tabsStore.closeTab(tab.path)
  if (nextPath) router.push(nextPath)
}

function handleContextMenu(event: MouseEvent, tab: TabItem) {
  contextMenuTab.value = tab
  contextMenuX.value = event.clientX
  contextMenuY.value = event.clientY
  contextMenuVisible.value = true
}

function handleContextMenuSelect(key: string) {
  contextMenuVisible.value = false
  const tab = contextMenuTab.value
  if (!tab) return

  switch (key) {
    case 'refresh':
      router.replace({ path: '/redirect' + tab.path })
      break
    case 'close': {
      const nextPath = tabsStore.closeTab(tab.path)
      if (nextPath) router.push(nextPath)
      break
    }
    case 'closeLeft':
      tabsStore.closeLeftTabs(tab.path)
      if (!tabsStore.tabs.find(item => item.path === route.path)) router.push(tab.path)
      break
    case 'closeRight':
      tabsStore.closeRightTabs(tab.path)
      if (!tabsStore.tabs.find(item => item.path === route.path)) router.push(tab.path)
      break
    case 'closeOther':
      tabsStore.closeOtherTabs(tab.path)
      if (route.path !== tab.path) router.push(tab.path)
      break
    case 'closeAll': {
      const homePath = tabsStore.closeAllTabs()
      router.push(homePath)
      break
    }
  }
}

function scrollToActiveTab() {
  if (!scrollRef.value) return
  const activeEl = scrollRef.value.querySelector('.tab-item.active') as HTMLElement | null
  activeEl?.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'center' })
}
</script>

<template>
  <div class="tab-bar">
    <div ref="scrollRef" class="tab-bar-scroll">
      <div class="tab-bar-inner">
        <div
          v-for="tab in tabsStore.tabs"
          :key="tab.path"
          class="tab-item"
          :class="{ active: tab.path === tabsStore.activeTab }"
          :style="tab.path === tabsStore.activeTab ? activeTabStyle : undefined"
          @click="handleClick(tab)"
          @contextmenu.prevent="handleContextMenu($event, tab)"
        >
          <span class="tab-title">{{ tab.title }}</span>
          <NIcon v-if="!tab.affix" size="14" class="tab-close" @click.stop="handleClose(tab)">
            <CloseOutline />
          </NIcon>
        </div>
      </div>
    </div>

    <NDropdown
      :show="contextMenuVisible"
      :options="contextMenuOptions"
      :x="contextMenuX"
      :y="contextMenuY"
      placement="bottom-start"
      @clickoutside="contextMenuVisible = false"
      @select="handleContextMenuSelect"
    />
  </div>
</template>

<style scoped>
.tab-bar {
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #e8e8e8;
  padding: 0 12px;
  height: 38px;
  user-select: none;
  flex-shrink: 0;
}

body.dark-theme .tab-bar {
  background: #1e1e20;
  border-bottom-color: #3f3f46;
}

.tab-bar-scroll {
  flex: 1;
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: none;
}

.tab-bar-scroll::-webkit-scrollbar {
  display: none;
}

.tab-bar-inner {
  display: flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}

.tab-item {
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 12px;
  border-radius: 4px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  transition: all 0.2s;
  flex-shrink: 0;
  gap: 4px;
  background: transparent;
  border: 1px solid transparent;
}

.tab-item:hover {
  color: #333;
  background: #f0f0f0;
}

.tab-item.active {
  color: var(--tab-active-color) !important;
  background: var(--tab-active-bg) !important;
  border-color: var(--tab-active-border) !important;
}

body.dark-theme .tab-item {
  color: #ffffffa6;
}

body.dark-theme .tab-item:hover {
  color: #ffffffd1;
  background: #2d2d30;
}

.tab-title {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tab-close {
  border-radius: 50%;
  padding: 1px;
  transition: all 0.2s;
}

.tab-close:hover {
  background: rgba(0, 0, 0, 0.1);
}

body.dark-theme .tab-close:hover {
  background: rgba(255, 255, 255, 0.1);
}
</style>
