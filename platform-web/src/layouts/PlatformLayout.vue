<script setup lang="ts">
import { computed, h, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NAvatar,
  NBreadcrumb,
  NBreadcrumbItem,
  NDropdown,
  NIcon,
  NLayout,
  NLayoutContent,
  NLayoutHeader,
  NLayoutSider,
  NMenu
} from 'naive-ui'
import type { MenuOption } from 'naive-ui'
import { ChevronDownOutline, ContractOutline, ExpandOutline, SearchOutline } from '@vicons/ionicons5'
import { logout } from '@/api/client'
import { useSessionStore } from '@/stores/session'
import { useNavigationStore } from '@/stores/navigation'
import { usePermissionStore } from '@/stores/permission'
import { useThemeStore } from '@/stores/theme'
import { resetNavigationRoutes } from '@/router'
import type { NavigationItem } from '@/types/navigation'
import CommandPalette from '@/components/CommandPalette.vue'
import SomirkLogo from '@/components/SomirkLogo.vue'
import SiteWatermark from '@/components/SiteWatermark.vue'
import TabBar from '@/components/TabBar.vue'
import ThemeSettings from '@/components/ThemeSettings.vue'
import { useTabsStore } from '@/stores/tabs'
import { useSiteStore } from '@/stores/site'
import { resolveNavIcon } from '@/utils/icons'

const router = useRouter()
const route = useRoute()
const session = useSessionStore()
const navigation = useNavigationStore()
const permission = usePermissionStore()
const theme = useThemeStore()
const tabsStore = useTabsStore()
const site = useSiteStore()
const paletteOpen = ref(false)
const collapsed = ref(localStorage.getItem('somirk-sider-collapsed') === 'true')
const isFullscreen = ref(false)

const displayName = computed(() => session.session?.user.displayName ?? '管理员')
const avatarInitial = computed(() => displayName.value.slice(0, 1).toUpperCase())
const avatarUrl = computed(() => session.session?.user.avatar ?? '')
const activeKey = computed(() => (route.meta.fullPath as string | undefined) ?? route.path)

const headerStyle = computed(() =>
  theme.headerUsePrimaryColor
    ? { background: theme.primaryColor, borderBottomColor: theme.primaryColor }
    : undefined
)

const breadcrumbs = computed(() => {
  const items: Array<{ title: string; path?: string }> = [{ title: '首页', path: '/' }]
  const title = route.meta.title as string | undefined
  if (title && route.path !== '/' && route.path !== '') {
    items.push({ title, path: route.path })
  }
  return items
})

function renderMenuIcon(name: string | null) {
  const Icon = resolveNavIcon(name)
  if (!Icon) return undefined
  return () => h(NIcon, { size: 18 }, { default: () => h(Icon) })
}

function toMenuOptions(items: NavigationItem[]): MenuOption[] {
  return items
    .filter(item => item.visible)
    .map(item => ({
      label: item.name,
      key: item.path || item.id,
      icon: renderMenuIcon(item.icon),
      children: item.children.length > 0 ? toMenuOptions(item.children) : undefined
    }))
}

const menuOptions = computed(() => toMenuOptions(navigation.tree))

function handleMenuUpdate(key: string) {
  if (key.startsWith('/')) router.push(key)
}

function handleCollapse(value: boolean) {
  collapsed.value = value
  localStorage.setItem('somirk-sider-collapsed', String(value))
}

async function handleLogout() {
  await logout()
  session.session = null
  permission.reset()
  navigation.reset()
  tabsStore.reset()
  resetNavigationRoutes()
  await router.replace('/login')
}

const userMenuOptions = [
  { label: '个人中心', key: 'profile' },
  { type: 'divider', key: 'd1' },
  { label: '退出登录', key: 'logout' }
]

function handleUserMenu(key: string) {
  if (key === 'profile') router.push('/profile')
  if (key === 'logout') void handleLogout()
}

function toggleFullscreen() {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
    isFullscreen.value = true
  } else {
    document.exitFullscreen()
    isFullscreen.value = false
  }
}

const onKeydown = (event: KeyboardEvent) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    paletteOpen.value = !paletteOpen.value
  }
}

onMounted(() => {
  addEventListener('keydown', onKeydown)
  void site.loadFromConfig()
})
onBeforeUnmount(() => removeEventListener('keydown', onKeydown))
</script>

<template>
  <NLayout has-sider class="layout" style="height: 100vh">
    <SiteWatermark />
    <NLayoutSider
      bordered
      collapse-mode="width"
      :collapsed-width="64"
      :width="240"
      :collapsed="collapsed"
      show-trigger
      class="layout-sider"
      @collapse="handleCollapse(true)"
      @expand="handleCollapse(false)"
    >
      <div
        class="logo"
        :class="{ 'logo-collapsed': collapsed, 'logo-primary': theme.headerUsePrimaryColor }"
        :style="theme.headerUsePrimaryColor ? { background: theme.primaryColor, borderBottomColor: theme.primaryColor } : undefined"
        @click="router.push('/')"
      >
        <SomirkLogo :collapsed="collapsed" :inverted="theme.headerUsePrimaryColor" />
      </div>
      <NMenu
        class="layout-menu"
        :value="activeKey"
        :collapsed="collapsed"
        :collapsed-width="64"
        :collapsed-icon-size="22"
        :options="menuOptions"
        default-expand-all
        @update:value="handleMenuUpdate"
      />
    </NLayoutSider>

    <NLayout class="layout-main">
      <NLayoutHeader
        bordered
        class="layout-header"
        :class="{ 'header-primary': theme.headerUsePrimaryColor }"
        :style="headerStyle"
      >
        <div class="header-left">
          <NBreadcrumb>
            <NBreadcrumbItem
              v-for="item in breadcrumbs"
              :key="item.title"
              :clickable="!!item.path"
              @click="item.path && router.push(item.path)"
            >
              {{ item.title }}
            </NBreadcrumbItem>
          </NBreadcrumb>
        </div>

        <div class="header-right">
          <div class="header-icon" title="搜索菜单" @click="paletteOpen = true">
            <NIcon size="20"><SearchOutline /></NIcon>
          </div>
          <div class="header-icon" :title="isFullscreen ? '退出全屏' : '全屏'" @click="toggleFullscreen">
            <NIcon size="20">
              <ContractOutline v-if="isFullscreen" />
              <ExpandOutline v-else />
            </NIcon>
          </div>
          <ThemeSettings />
          <NDropdown :options="userMenuOptions" @select="handleUserMenu">
            <div class="user-info">
              <NAvatar round size="small" :src="avatarUrl || undefined">
                {{ avatarUrl ? undefined : avatarInitial }}
              </NAvatar>
              <span class="user-name">{{ displayName }}</span>
              <NIcon size="16"><ChevronDownOutline /></NIcon>
            </div>
          </NDropdown>
        </div>
      </NLayoutHeader>

      <TabBar v-if="theme.showTabs" />

      <NLayoutContent class="layout-content" content-style="padding: 20px;">
        <RouterView v-slot="{ Component }">
          <Transition name="fade" mode="out-in">
            <component :is="Component" />
          </Transition>
        </RouterView>
      </NLayoutContent>
    </NLayout>

    <CommandPalette v-model:show="paletteOpen" />
  </NLayout>
</template>

<style scoped>
.layout-main {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.layout-sider :deep(.n-layout-sider-scroll-container) {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.layout-menu {
  flex: 1;
  min-height: 0;
  padding: 12px 8px;
  overflow-x: hidden;
  overflow-y: auto;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  gap: 12px;
  border-bottom: 1px solid #e5e7eb;
  cursor: pointer;
  flex-shrink: 0;
}

.logo.logo-collapsed {
  padding: 0 16px;
  justify-content: center;
}

.logo.logo-primary .logo-text {
  color: #fff;
}

.logo-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 700;
  flex-shrink: 0;
}

.logo-text {
  font-size: 18px;
  font-weight: 700;
  color: #111827;
  white-space: nowrap;
}

body.dark-theme .logo {
  background: #18181c;
  border-bottom-color: #3f3f46;
}

body.dark-theme .logo-text {
  color: #ffffffd1;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background: #fff;
}

body.dark-theme .layout-header {
  background: #18181c;
}

.layout-header {
  height: 60px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.header-left {
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.header-primary :deep(.n-breadcrumb-item__link),
.header-primary :deep(.n-breadcrumb-item__separator),
.header-primary .user-name {
  color: rgba(255, 255, 255, 0.9) !important;
}

.header-primary .header-icon {
  color: #fff;
}

.header-primary .header-icon:hover {
  background: rgba(255, 255, 255, 0.15);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
  margin-left: auto;
}

.header-icon {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  cursor: pointer;
  color: #4b5563;
  transition: background 0.2s;
}

.header-icon:hover {
  background: #f3f4f6;
}

body.dark-theme .header-icon {
  color: #ffffffa6;
}

body.dark-theme .header-icon:hover {
  background: #27272a;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 8px;
  margin-left: 4px;
}

.user-info:hover {
  background: #f3f4f6;
}

body.dark-theme .user-info:hover {
  background: #27272a;
}

.user-name {
  font-size: 14px;
  font-weight: 500;
  color: #1f2937;
}

body.dark-theme .user-name {
  color: #ffffffd1;
}
</style>
