<script setup lang="ts">
import { computed, markRaw, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NAvatar,
  NCard,
  NCarousel,
  NDescriptions,
  NDescriptionsItem,
  NGi,
  NGrid,
  NIcon,
  NSkeleton,
  NTimeline,
  NTimelineItem
} from 'naive-ui'
import {
  CloudOutline,
  MenuOutline,
  PeopleOutline,
  PersonOutline,
  RocketOutline,
  SettingsOutline,
  ShieldCheckmarkOutline,
  SparklesOutline
} from '@vicons/ionicons5'
import { dashboardApi, type DashboardStats } from '@/api/profile'
import { usePermissionStore } from '@/stores/permission'
import { useSessionStore } from '@/stores/session'
import { useThemeStore } from '@/stores/theme'

const router = useRouter()
const session = useSessionStore()
const permission = usePermissionStore()
const theme = useThemeStore()
const stats = ref<DashboardStats | null>(null)
const loading = ref(true)
const currentTime = ref('')
const currentDate = ref('')
let timer: number | undefined

const displayName = computed(() => session.session?.user.displayName ?? '管理员')

const banners = [
  { title: 'Somirk Studio', subtitle: '个人开发者后台脚手架', bgColor: 'linear-gradient(135deg, #111827 0%, #374151 100%)', icon: markRaw(RocketOutline) },
  { title: '技术栈', subtitle: 'Vue 3 + Naive UI', bgColor: 'linear-gradient(135deg, #2563eb 0%, #60a5fa 100%)', icon: markRaw(SparklesOutline) },
  { title: '系统配置', subtitle: '存储 / 短信 / 邮件一站式配置', bgColor: 'linear-gradient(135deg, #7c3aed 0%, #a78bfa 100%)', icon: markRaw(SettingsOutline) },
  { title: 'Mock 演示', subtitle: '无需后端即可完整体验', bgColor: 'linear-gradient(135deg, #059669 0%, #34d399 100%)', icon: markRaw(CloudOutline) }
]

const statCards = computed(() => [
  { title: '用户总数', value: stats.value?.userCount ?? 0, icon: PersonOutline, color: '#111827', bgColor: '#F3F4F6' },
  { title: '角色数量', value: stats.value?.roleCount ?? 0, icon: PeopleOutline, color: '#059669', bgColor: '#D1FAE5' },
  { title: '菜单数量', value: stats.value?.menuCount ?? 0, icon: MenuOutline, color: '#2563EB', bgColor: '#DBEAFE' },
  { title: '权限数量', value: stats.value?.permissionCount ?? 0, icon: ShieldCheckmarkOutline, color: '#D97706', bgColor: '#FEF3C7' }
])

const shortcuts = computed(() => [
  { name: '用户管理', path: '/system/user', icon: PersonOutline, permission: 'system:user:list', color: '#111827', bgColor: '#F3F4F6' },
  { name: '角色管理', path: '/system/role', icon: PeopleOutline, permission: 'system:role:list', color: '#059669', bgColor: '#D1FAE5' },
  { name: '菜单管理', path: '/system/menu', icon: MenuOutline, permission: 'system:menu:list', color: '#2563EB', bgColor: '#DBEAFE' },
  { name: '系统配置', path: '/system/settings', icon: SettingsOutline, permission: 'system:settings:view', color: '#7C3AED', bgColor: '#EDE9FE' },
  { name: '文件管理', path: '/file/list', icon: CloudOutline, permission: 'system:file:list', color: '#DC2626', bgColor: '#FEE2E2' },
  { name: '代码生成', path: '/tool/gen', icon: RocketOutline, permission: 'dev:codegen:view', color: theme.primaryColor, bgColor: theme.primaryColor + '15' }
].filter(item => permission.can(item.permission)))

const changelog = [
  { version: 'v0.2.0', date: '2026-07-20', type: 'success' as const, changes: ['Somirk Studio 品牌视觉与侧栏图标修复', '日志/监控/文件/通知按 Mars 交互重做', '移除组织管理，聚焦个人开发者常用模块'] }
]

function getGreeting() {
  const hour = new Date().getHours()
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
}

function tickClock() {
  const now = new Date()
  currentTime.value = now.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
  currentDate.value = now.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' })
}

onMounted(async () => {
  tickClock()
  timer = window.setInterval(tickClock, 1000)
  try { stats.value = await dashboardApi.stats() } finally { loading.value = false }
})

onBeforeUnmount(() => { if (timer) window.clearInterval(timer) })
</script>

<template>
  <div class="dashboard">
    <div class="welcome-section">
      <NCard class="welcome-info" bordered size="small">
        <div class="welcome-header">
          <NAvatar round :size="56">{{ displayName.slice(0, 1) }}</NAvatar>
          <div>
            <h1 class="welcome-title">{{ getGreeting() }}，{{ displayName }} 👋</h1>
            <p class="welcome-desc">这是您的管理控制台，您可以在这里管理系统的各项功能。</p>
          </div>
        </div>
        <div class="welcome-time">
          <div class="time-display">{{ currentTime }}</div>
          <div class="date-display">{{ currentDate }}</div>
        </div>
      </NCard>
      <div class="welcome-banner">
        <NCarousel autoplay :interval="5000" dot-type="line" :show-arrow="true" class="banner-carousel">
          <div v-for="(banner, index) in banners" :key="index" class="banner-item" :style="{ background: banner.bgColor }">
            <div class="banner-content">
              <div>
                <h3>{{ banner.title }}</h3>
                <p>{{ banner.subtitle }}</p>
              </div>
              <NIcon size="64" color="rgba(255,255,255,0.35)"><component :is="banner.icon" /></NIcon>
            </div>
          </div>
        </NCarousel>
      </div>
    </div>

    <div class="stat-cards">
      <NCard v-for="stat in statCards" :key="stat.title" class="stat-card" bordered size="small">
        <div class="stat-content">
          <div class="stat-icon" :style="{ background: stat.bgColor }">
            <NIcon size="24" :color="stat.color"><component :is="stat.icon" /></NIcon>
          </div>
          <div>
            <NSkeleton v-if="loading" :width="48" :height="28" />
            <div v-else class="stat-value">{{ stat.value }}</div>
            <div class="stat-title">{{ stat.title }}</div>
          </div>
        </div>
      </NCard>
    </div>

    <NGrid cols="1 l:2" responsive="screen" :x-gap="20" :y-gap="20">
      <NGi>
        <NCard title="快捷入口" bordered size="small">
          <div class="shortcuts-grid">
            <div v-for="item in shortcuts" :key="item.path" class="shortcut-item" @click="router.push(item.path)">
              <div class="shortcut-icon" :style="{ background: item.bgColor }">
                <NIcon size="24" :color="item.color"><component :is="item.icon" /></NIcon>
              </div>
              <div class="shortcut-name">{{ item.name }}</div>
            </div>
          </div>
        </NCard>
      </NGi>
      <NGi>
        <NCard title="更新日志" bordered size="small">
          <NTimeline>
            <NTimelineItem v-for="log in changelog" :key="log.version" :type="log.type" :title="log.version" :time="log.date">
              <ul class="changelog-list"><li v-for="(item, idx) in log.changes" :key="idx">{{ item }}</li></ul>
            </NTimelineItem>
          </NTimeline>
        </NCard>
      </NGi>
    </NGrid>

    <NGrid cols="1 l:2" responsive="screen" :x-gap="20" :y-gap="20">
      <NGi>
        <NCard title="系统信息" bordered size="small">
          <NDescriptions :column="1" label-placement="left">
            <NDescriptionsItem label="系统名称">Somirk Admin</NDescriptionsItem>
            <NDescriptionsItem label="系统版本">v0.1.0</NDescriptionsItem>
            <NDescriptionsItem label="前端框架">Vue 3 + Naive UI</NDescriptionsItem>
            <NDescriptionsItem label="运行模式">Mock 演示</NDescriptionsItem>
          </NDescriptions>
        </NCard>
      </NGi>
      <NGi>
        <NCard title="关于项目" bordered size="small">
          <p class="about-text">Somirk Admin 是个人开发者后台脚手架，集成系统配置、存储、短信、邮件等常用能力，fork 即用。</p>
          <ul class="about-list">
            <li>开源可二开</li>
            <li>配置热生效（Mock）</li>
            <li>不含小程序/公众号配置</li>
          </ul>
        </NCard>
      </NGi>
    </NGrid>
  </div>
</template>

<style scoped>
.dashboard { display: grid; gap: 20px; }
.welcome-section { display: grid; grid-template-columns: 1.2fr 0.8fr; gap: 20px; }
.welcome-info { border-radius: 12px; }
.welcome-info :deep(.n-card__content) {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 20px;
  min-height: 180px;
}
.welcome-header { display: flex; gap: 16px; align-items: center; }
.welcome-title { margin: 0 0 8px; font-size: 24px; font-weight: 700; color: #111827; }
.welcome-desc { margin: 0; color: #6b7280; font-size: 14px; }
.time-display { font-size: 32px; font-weight: 700; color: #111827; }
.date-display { margin-top: 4px; color: #6b7280; font-size: 14px; }
body.dark-theme .welcome-title,
body.dark-theme .time-display,
body.dark-theme .stat-value { color: rgba(255, 255, 255, 0.9); }
body.dark-theme .welcome-desc,
body.dark-theme .date-display,
body.dark-theme .stat-title,
body.dark-theme .shortcut-name,
body.dark-theme .changelog-list,
body.dark-theme .about-text,
body.dark-theme .about-list { color: rgba(255, 255, 255, 0.55); }
.welcome-banner { border-radius: 12px; overflow: hidden; min-height: 180px; }
.banner-carousel, .banner-item { height: 100%; min-height: 180px; }
.banner-content { height: 100%; padding: 24px; color: #fff; display: flex; align-items: center; justify-content: space-between; }
.banner-content h3 { margin: 0 0 8px; font-size: 22px; }
.banner-content p { margin: 0; opacity: 0.92; }
.stat-cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 20px; }
.stat-card { border-radius: 12px; }
.stat-content { display: flex; align-items: center; gap: 16px; }
.stat-icon { width: 52px; height: 52px; border-radius: 12px; display: flex; align-items: center; justify-content: center; }
.stat-value { font-size: 28px; font-weight: 700; color: #111827; line-height: 1.2; }
.stat-title { margin-top: 4px; font-size: 14px; color: #6b7280; }
.shortcuts-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.shortcut-item { display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 16px 8px; border-radius: 12px; cursor: pointer; transition: background 0.2s; }
.shortcut-item:hover { background: #f3f4f6; }
body.dark-theme .shortcut-item:hover { background: rgba(255, 255, 255, 0.08); }
body.dark-theme .shortcut-name { color: #ffffffa6; }
body.dark-theme .stat-card :deep(.n-card) { background: #18181c; }
.shortcut-icon { width: 48px; height: 48px; border-radius: 12px; display: flex; align-items: center; justify-content: center; }
.shortcut-name { font-size: 13px; color: #374151; }
.changelog-list { margin: 0; padding-left: 18px; color: #6b7280; font-size: 13px; }
.about-text { margin: 0 0 12px; color: #4b5563; line-height: 1.6; }
.about-list { margin: 0; padding-left: 18px; color: #6b7280; }
@media (max-width: 1100px) { .stat-cards { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 768px) { .welcome-section { grid-template-columns: 1fr; } .stat-cards { grid-template-columns: 1fr; } .shortcuts-grid { grid-template-columns: repeat(2, 1fr); } }
</style>