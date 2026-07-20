<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NAvatar,
  NButton,
  NCard,
  NGi,
  NGrid,
  NIcon,
  NList,
  NListItem,
  NSkeleton,
  NText
} from 'naive-ui'
import {
  PeopleOutline,
  PulseOutline,
  ServerOutline,
  TimeOutline,
  TrendingUpOutline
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

const statCards = computed(() => [
  {
    title: '注册用户',
    value: stats.value?.userCount ?? 0,
    icon: PeopleOutline,
    color: theme.primaryColor,
    bgColor: `${theme.primaryColor}15`
  },
  {
    title: '今日登录',
    value: stats.value?.todayLoginCount ?? 0,
    icon: TrendingUpOutline,
    color: '#1890ff',
    bgColor: '#1890ff15'
  },
  {
    title: '在线用户',
    value: stats.value?.onlineUserCount ?? 0,
    icon: PulseOutline,
    color: '#722ed1',
    bgColor: '#722ed115'
  },
  {
    title: '系统模块',
    value: stats.value?.moduleCount ?? 0,
    icon: ServerOutline,
    color: '#fa8c16',
    bgColor: '#fa8c1615'
  }
])

const shortcuts = computed(() =>
  [
    { name: '用户管理', path: '/system/user', icon: 'i-carbon-user', permission: 'system:user:list', color: '#1890ff', bg: '#1890ff15' },
    { name: '角色管理', path: '/system/role', icon: 'i-carbon-user-role', permission: 'system:role:list', color: '#722ed1', bg: '#722ed115' },
    { name: '菜单管理', path: '/system/menu', icon: 'i-carbon-menu', permission: 'system:menu:list', color: theme.primaryColor, bg: `${theme.primaryColor}15` },
    { name: '部门管理', path: '/system/dept', icon: 'i-carbon-tree-view', permission: 'system:dept:list', color: '#13c2c2', bg: '#13c2c215' },
    { name: '字典管理', path: '/system/dict', icon: 'i-carbon-catalog', permission: 'system:dict:list', color: '#fa8c16', bg: '#fa8c1615' },
    { name: '登录日志', path: '/system/login-log', icon: 'i-carbon-login', permission: 'system:loginlog:list', color: '#eb2f96', bg: '#eb2f9615' }
  ].filter(item => permission.can(item.permission))
)

function getGreeting() {
  const hour = new Date().getHours()
  if (hour < 12) return '早上好'
  if (hour < 18) return '下午好'
  return '晚上好'
}

function tickClock() {
  const now = new Date()
  currentTime.value = now.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  currentDate.value = now.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long'
  })
}

function formatTime(value: string) {
  if (!value) return '--'
  return value.replace('T', ' ').slice(0, 19)
}

onMounted(async () => {
  tickClock()
  timer = window.setInterval(tickClock, 1000)
  try {
    stats.value = await dashboardApi.stats()
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<template>
  <div class="dashboard">
    <NCard class="welcome-card" :bordered="false">
      <div class="welcome-section">
        <div class="welcome-info">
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
        </div>
        <div class="welcome-banner" :style="{ background: `linear-gradient(135deg, ${theme.primaryColor}, ${theme.primaryColor}cc)` }">
          <div>
            <h3>Somirk Admin</h3>
            <p>对齐 mars-admin 的企业后台脚手架</p>
          </div>
          <NIcon size="56" color="rgba(255,255,255,0.85)"><TimeOutline /></NIcon>
        </div>
      </div>
    </NCard>

    <div class="stat-cards">
      <NCard v-for="stat in statCards" :key="stat.title" class="stat-card" :bordered="false">
        <div class="stat-content">
          <div class="stat-icon" :style="{ background: stat.bgColor }">
            <NIcon size="24" :color="stat.color"><component :is="stat.icon" /></NIcon>
          </div>
          <div class="stat-info">
            <NSkeleton v-if="loading" :width="48" :height="28" />
            <div v-else class="stat-value">{{ stat.value }}</div>
            <div class="stat-title">{{ stat.title }}</div>
          </div>
        </div>
      </NCard>
    </div>

    <NGrid cols="1 l:2" responsive="screen" :x-gap="20" :y-gap="20">
      <NGi>
        <NCard title="快捷入口" class="panel-card" :bordered="false">
          <div class="shortcuts-grid">
            <div
              v-for="item in shortcuts"
              :key="item.path"
              class="shortcut-item"
              @click="router.push(item.path)"
            >
              <div class="shortcut-icon" :style="{ background: item.bg, color: item.color }">
                <i :class="item.icon" />
              </div>
              <div class="shortcut-name">{{ item.name }}</div>
            </div>
          </div>
          <NText v-if="shortcuts.length === 0" depth="3">暂无可用入口</NText>
        </NCard>
      </NGi>
      <NGi>
        <NCard class="panel-card" :bordered="false">
          <template #header>
            <NSpace justify="space-between" align="center" style="width: 100%">
              <span>最近登录</span>
              <NButton
                v-if="permission.can('system:loginlog:list')"
                text
                type="primary"
                @click="router.push('/system/login-log')"
              >
                查看全部
              </NButton>
            </NSpace>
          </template>
          <NList v-if="(stats?.recentLogins?.length ?? 0) > 0">
            <NListItem v-for="(item, index) in stats?.recentLogins ?? []" :key="index">
              <NSpace justify="space-between" style="width: 100%">
                <NText strong>{{ item.username || '未知用户' }}</NText>
                <NText depth="3">{{ item.ip || '未知 IP' }}</NText>
              </NSpace>
              <template #suffix>
                <NText depth="3" style="font-size: 12px">{{ formatTime(item.createdAt) }}</NText>
              </template>
            </NListItem>
          </NList>
          <NText v-else depth="3">暂无登录记录</NText>
        </NCard>
      </NGi>
    </NGrid>
  </div>
</template>

<style scoped>
.dashboard {
  display: grid;
  gap: 20px;
}

.welcome-card,
.panel-card,
.stat-card {
  border-radius: 12px;
}

.welcome-section {
  display: grid;
  grid-template-columns: 1.2fr 0.8fr;
  gap: 20px;
  align-items: stretch;
}

.welcome-info {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 20px;
}

.welcome-header {
  display: flex;
  gap: 16px;
  align-items: center;
}

.welcome-title {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 700;
  color: #111827;
}

body.dark-theme .welcome-title {
  color: #ffffffd1;
}

.welcome-desc {
  margin: 0;
  color: #6b7280;
  font-size: 14px;
  line-height: 1.6;
}

.welcome-time .time-display {
  font-size: 32px;
  font-weight: 700;
  color: #111827;
}

body.dark-theme .welcome-time .time-display {
  color: #ffffffd1;
}

.welcome-time .date-display {
  margin-top: 4px;
  color: #6b7280;
  font-size: 14px;
}

.welcome-banner {
  border-radius: 12px;
  padding: 24px;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.welcome-banner h3 {
  margin: 0 0 8px;
  font-size: 20px;
}

.welcome-banner p {
  margin: 0;
  opacity: 0.9;
  font-size: 14px;
}

.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #111827;
  line-height: 1.2;
}

body.dark-theme .stat-value {
  color: #ffffffd1;
}

.stat-title {
  margin-top: 4px;
  font-size: 14px;
  color: #6b7280;
}

.shortcuts-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.shortcut-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 16px 8px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.2s;
}

.shortcut-item:hover {
  background: #f3f4f6;
}

body.dark-theme .shortcut-item:hover {
  background: #27272a;
}

.shortcut-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
}

.shortcut-name {
  font-size: 13px;
  color: #374151;
}

body.dark-theme .shortcut-name {
  color: #ffffffa6;
}

@media (max-width: 1100px) {
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .welcome-section {
    grid-template-columns: 1fr;
  }

  .stat-cards {
    grid-template-columns: 1fr;
  }

  .shortcuts-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
