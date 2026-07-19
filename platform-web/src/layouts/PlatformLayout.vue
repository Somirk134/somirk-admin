<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useSessionStore } from '@/stores/session'
import { useNavigationStore } from '@/stores/navigation'
import { useThemeStore } from '@/stores/theme'
import { navigationIcon, routeNavigationItems } from '@/router/dynamic'
import CommandPalette from '@/components/CommandPalette.vue'

const router = useRouter()
const session = useSessionStore()
const navigation = useNavigationStore()
const theme = useThemeStore()
const paletteOpen = ref(false)

const navItems = computed(() => routeNavigationItems(navigation.tree))
const tenantName = computed(() => session.session?.tenants.find(t => t.id === session.session?.tenantId)?.name ?? '工作空间')

const onKeydown = (event: KeyboardEvent) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault(); paletteOpen.value = !paletteOpen.value
  }
}
onMounted(() => addEventListener('keydown', onKeydown))
onBeforeUnmount(() => removeEventListener('keydown', onKeydown))
</script>

<template>
  <div class="shell">
    <aside class="sidebar">
      <button class="brand focus-ring" aria-label="返回工作台" @click="router.push('/')"><span>S</span></button>
      <nav aria-label="主导航">
        <RouterLink
          v-for="item in navItems"
          :key="item.id"
          :to="item.path!"
          class="nav-item"
          :title="item.name"
        >
          <i :class="navigationIcon(item.icon)" />
        </RouterLink>
      </nav>
      <div class="sidebar-bottom">
        <button class="nav-item focus-ring" title="切换主题" @click="theme.cycle"><i class="i-carbon-sun" /></button>
        <button class="avatar focus-ring" title="个人中心">管</button>
      </div>
    </aside>

    <main class="main-area">
      <header class="topbar">
        <button class="command-trigger focus-ring" @click="paletteOpen = true">
          <i class="i-carbon-search" /><span>搜索、跳转或执行命令</span><kbd>⌘ K</kbd>
        </button>
        <div class="top-actions">
          <button class="icon-button focus-ring" aria-label="通知"><i class="i-carbon-notification" /></button>
          <span class="tenant-chip">{{ tenantName }}</span>
        </div>
      </header>
      <section class="page"><RouterView /></section>
    </main>
    <CommandPalette v-model:show="paletteOpen" />
  </div>
</template>
