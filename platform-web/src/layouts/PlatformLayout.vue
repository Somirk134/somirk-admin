<script setup lang="ts">
import { computed, h, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NLayout, NLayoutContent, NLayoutHeader, NLayoutSider, NMenu } from 'naive-ui'
import type { MenuOption } from 'naive-ui'
import { useSessionStore } from '@/stores/session'
import { useNavigationStore } from '@/stores/navigation'
import { useThemeStore } from '@/stores/theme'
import { navigationIcon } from '@/router/dynamic'
import type { NavigationItem } from '@/types/navigation'
import CommandPalette from '@/components/CommandPalette.vue'

const router = useRouter()
const route = useRoute()
const session = useSessionStore()
const navigation = useNavigationStore()
const theme = useThemeStore()
const paletteOpen = ref(false)
const collapsed = ref(false)

const tenantName = computed(() => session.session?.tenants.find(t => t.id === session.session?.tenantId)?.name ?? '工作空间')
const activeKey = computed(() => (route.meta.fullPath as string | undefined) ?? route.path)

function toMenuOptions(items: NavigationItem[]): MenuOption[] {
  return items
    .filter(item => item.visible)
    .map(item => ({
      label: item.name,
      key: item.path || item.id,
      icon: () => h('i', { class: navigationIcon(item.icon) }),
      children: item.children.length > 0 ? toMenuOptions(item.children) : undefined
    }))
}

const menuOptions = computed(() => toMenuOptions(navigation.tree))

function handleMenuUpdate(key: string) {
  if (key.startsWith('/')) router.push(key)
}

const onKeydown = (event: KeyboardEvent) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    paletteOpen.value = !paletteOpen.value
  }
}

onMounted(() => addEventListener('keydown', onKeydown))
onBeforeUnmount(() => removeEventListener('keydown', onKeydown))
</script>

<template>
  <NLayout has-sider class="admin-shell">
    <NLayoutSider
      bordered
      collapse-mode="width"
      :collapsed-width="64"
      :width="240"
      :collapsed="collapsed"
      class="admin-sider"
      @collapse="collapsed = true"
      @expand="collapsed = false"
    >
      <div class="brand-block" @click="router.push('/')">
        <span class="brand-mark">S</span>
        <span v-if="!collapsed" class="brand-text">Somirk Admin</span>
      </div>
      <NMenu
        :value="activeKey"
        :collapsed="collapsed"
        :collapsed-width="64"
        :collapsed-icon-size="22"
        :options="menuOptions"
        @update:value="handleMenuUpdate"
      />
    </NLayoutSider>

    <NLayout>
      <NLayoutHeader bordered class="admin-header">
        <button class="command-trigger focus-ring" @click="paletteOpen = true">
          <i class="i-carbon-search" /><span>搜索、跳转或执行命令</span><kbd>⌘ K</kbd>
        </button>
        <div class="top-actions">
          <button class="icon-button focus-ring" title="切换主题" @click="theme.cycle"><i class="i-carbon-sun" /></button>
          <button class="icon-button focus-ring" aria-label="通知"><i class="i-carbon-notification" /></button>
          <span class="tenant-chip">{{ tenantName }}</span>
          <button class="avatar focus-ring" title="个人中心">管</button>
        </div>
      </NLayoutHeader>
      <NLayoutContent class="admin-content">
        <RouterView />
      </NLayoutContent>
    </NLayout>

    <CommandPalette v-model:show="paletteOpen" />
  </NLayout>
</template>
