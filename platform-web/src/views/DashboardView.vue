<script setup lang="ts">
import { computed, markRaw, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NAvatar,
  NCard,
  NCarousel,
  NDivider,
  NGi,
  NGrid,
  NIcon,
  NPopover,
  NSkeleton,
  NSpace,
  NTimeline,
  NTimelineItem
} from 'naive-ui'
import {
  DocumentTextOutline,
  HardwareChipOutline,
  LockClosedOutline,
  LogoWechat,
  MailOutline,
  MenuOutline,
  PeopleOutline,
  PersonOutline,
  PieChartOutline,
  RefreshOutline,
  RocketOutline,
  ServerOutline,
  SettingsOutline,
  ShieldCheckmarkOutline,
  SparklesOutline,
  StarOutline,
  TimerOutline
} from '@vicons/ionicons5'
import GiteeIcon from '@/components/icons/GiteeIcon.vue'
import { dashboardApi, type DashboardOverview } from '@/api/profile'
import { usePermissionStore } from '@/stores/permission'
import { useSessionStore } from '@/stores/session'

const router = useRouter()
const session = useSessionStore()
const permission = usePermissionStore()
const overview = ref<DashboardOverview | null>(null)
const loading = ref(true)
const currentTime = ref('')
const currentDate = ref('')
let timer: number | undefined

const displayName = computed(() => session.session?.user.displayName ?? '管理员')

const banners = computed(() => {
  const siteName = overview.value?.system.siteName || 'Somirk Admin'
  return [
    { title: siteName, subtitle: overview.value?.system.siteDescription || '个人开发者后台脚手架', bgColor: 'linear-gradient(135deg, #111827 0%, #374151 100%)', icon: markRaw(RocketOutline) },
    { title: '技术栈', subtitle: `${overview.value?.system.frontendFramework ?? 'Vue 3 + Naive UI'} · ${overview.value?.system.backendFramework ?? 'Spring Boot 3'}`, bgColor: 'linear-gradient(135deg, #2563eb 0%, #60a5fa 100%)', icon: markRaw(SparklesOutline) },
    { title: '系统配置', subtitle: '文件存储 / 短信 / 邮件 / 支付统一配置', bgColor: 'linear-gradient(135deg, #7c3aed 0%, #a78bfa 100%)', icon: markRaw(SettingsOutline) },
    { title: '接口安全', subtitle: '全局加密 · 滑块验证码 · RBAC 权限', bgColor: 'linear-gradient(135deg, #059669 0%, #34d399 100%)', icon: markRaw(LockClosedOutline) }
  ]
})

const statCards = computed(() => [
  { title: '用户总数', value: overview.value?.stats.userCount ?? 0, icon: PersonOutline, color: '#111827', bgColor: '#F3F4F6' },
  { title: '角色数量', value: overview.value?.stats.roleCount ?? 0, icon: PeopleOutline, color: '#059669', bgColor: '#D1FAE5' },
  { title: '菜单数量', value: overview.value?.stats.menuCount ?? 0, icon: MenuOutline, color: '#2563EB', bgColor: '#DBEAFE' },
  { title: '权限数量', value: overview.value?.stats.permissionCount ?? 0, icon: ShieldCheckmarkOutline, color: '#D97706', bgColor: '#FEF3C7' }
])

const shortcuts = computed(() => [
  { name: '用户管理', path: '/system/user', icon: markRaw(PersonOutline), permission: 'system:user:list', color: '#111827', bgColor: '#F3F4F6' },
  { name: '角色管理', path: '/system/role', icon: markRaw(PeopleOutline), permission: 'system:role:list', color: '#059669', bgColor: '#D1FAE5' },
  { name: '菜单管理', path: '/system/menu', icon: markRaw(MenuOutline), permission: 'system:menu:list', color: '#2563EB', bgColor: '#DBEAFE' },
  { name: '系统配置', path: '/system/settings', icon: markRaw(SettingsOutline), permission: 'system:settings:view', color: '#7C3AED', bgColor: '#EDE9FE' },
  { name: '定时任务', path: '/monitor/job', icon: markRaw(TimerOutline), permission: 'monitor:job:list', color: '#DC2626', bgColor: '#FEE2E2' },
  { name: '服务监控', path: '/monitor/server', icon: markRaw(HardwareChipOutline), permission: 'monitor:server:view', color: '#0891B2', bgColor: '#CFFAFE' },
  { name: '服务器管理', path: '/monitor/server-manager', icon: markRaw(ServerOutline), permission: 'monitor:server-manager:list', color: '#EA580C', bgColor: '#FFEDD5' },
  { name: 'SQL监控', path: '/monitor/druid', icon: markRaw(PieChartOutline), permission: 'monitor:druid:list', color: '#4F46E5', bgColor: '#E0E7FF' }
].filter(item => permission.can(item.permission)))

const changelog = computed(() => overview.value?.changelog ?? [])

const systemInfo = computed(() => ({
  siteName: overview.value?.system.siteName || 'Somirk Admin',
  backendVersion: overview.value?.system.backendVersion || '0.2.1',
  frontendFramework: overview.value?.system.frontendFramework || 'Vue 3 + Naive UI',
  backendFramework: overview.value?.system.backendFramework || 'Spring Boot 4',
  databaseLabel: overview.value?.system.databaseLabel || 'MySQL 8.0',
  cacheLabel: overview.value?.system.cacheLabel || 'Redis'
}))

const systemInfoRows = computed(() => [
  { label: '系统名称', value: systemInfo.value.siteName },
  { label: '系统版本', value: `v${systemInfo.value.backendVersion}` },
  { label: '前端框架', value: systemInfo.value.frontendFramework },
  { label: '后端框架', value: systemInfo.value.backendFramework },
  { label: '数据库', value: systemInfo.value.databaseLabel },
  { label: '缓存', value: systemInfo.value.cacheLabel }
])

const projectDesc = computed(() => {
  const name = overview.value?.system.siteName || 'Somirk Admin'
  return `${name} 是一个基于 Spring Boot 4 + Vue 3 的现代化后台管理系统，采用最新的技术栈，提供完整的权限管理、系统配置、监控日志等功能。`
})

const projectStats = [
  { label: '开源免费', icon: StarOutline, color: '#F59E0B' },
  { label: '持续更新', icon: RefreshOutline, color: '#10B981' },
  { label: '文档完善', icon: DocumentTextOutline, color: '#3B82F6' }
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
  try {
    overview.value = await dashboardApi.overview()
  } finally {
    loading.value = false
  }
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

    <NGrid class="middle-section" cols="1 l:2" responsive="screen" :x-gap="16" :y-gap="16">
      <NGi>
        <NCard title="快捷入口" bordered size="small" class="shortcuts-card">
          <div class="shortcuts-grid">
            <div
              v-for="item in shortcuts"
              :key="item.path"
              class="shortcut-item"
              @click="router.push(item.path)"
            >
              <div class="shortcut-icon" :style="{ background: item.bgColor }">
                <NIcon size="20" :color="item.color"><component :is="item.icon" /></NIcon>
              </div>
              <div class="shortcut-name">{{ item.name }}</div>
            </div>
          </div>
        </NCard>
      </NGi>
      <NGi>
        <NCard bordered size="small" class="changelog-card">
          <template #header>
            <div class="panel-card-header">
              <span>更新日志</span>
              <span class="panel-card-tip">来自 changelog.json</span>
            </div>
          </template>
          <div class="changelog-scroll">
            <NSkeleton v-if="loading" text :repeat="3" />
            <NTimeline v-else class="changelog-timeline">
              <NTimelineItem
                v-for="log in changelog"
                :key="log.version"
                :type="log.type"
                :title="log.version"
                :time="log.date"
              >
                <ul class="changelog-list"><li v-for="(item, idx) in log.changes" :key="idx">{{ item }}</li></ul>
              </NTimelineItem>
            </NTimeline>
          </div>
        </NCard>
      </NGi>
    </NGrid>

    <NGrid class="bottom-section" cols="1 l:2" responsive="screen" :x-gap="16" :y-gap="16">
      <NGi>
        <NCard title="系统信息" bordered size="small" class="system-card">
          <NSkeleton v-if="loading" text :repeat="6" />
          <ul v-else class="info-list">
            <li v-for="row in systemInfoRows" :key="row.label" class="info-row">
              <span class="info-label">{{ row.label }}</span>
              <span class="info-value">{{ row.value }}</span>
            </li>
          </ul>
        </NCard>
      </NGi>
      <NGi>
        <NCard title="关于作者" bordered size="small" class="author-card">
          <NSkeleton v-if="loading" text :repeat="6" />
          <template v-else>
            <div class="author-content">
              <div class="author-avatar">
                <NAvatar round :size="64" :src="overview?.system.authorAvatarUrl || '/author-avatar.png'" />
              </div>
              <div class="author-info">
                <h3 class="author-name">{{ overview?.system.authorName || 'Somirk' }}</h3>
                <p class="author-desc">{{ overview?.system.authorBio }}</p>
                <div class="author-links">
                  <NSpace :size="10">
                    <a
                      :href="overview?.system.repositoryUrl"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="author-link"
                    >
                      <GiteeIcon :size="16" />
                      <span>Gitee</span>
                    </a>
                    <NPopover trigger="hover" placement="top">
                      <template #trigger>
                        <span class="author-link wechat-link">
                          <NIcon size="16" color="#07C160"><LogoWechat /></NIcon>
                          <span>微信</span>
                        </span>
                      </template>
                      <div class="wechat-info">
                        <NIcon size="16" color="#07C160"><LogoWechat /></NIcon>
                        <span>{{ overview?.system.contactWechat }}</span>
                      </div>
                    </NPopover>
                    <a
                      v-if="overview?.system.contactEmail"
                      :href="`mailto:${overview.system.contactEmail}`"
                      class="author-link"
                    >
                      <NIcon size="16" color="#2563EB"><MailOutline /></NIcon>
                      <span>邮箱</span>
                    </a>
                  </NSpace>
                </div>
              </div>
            </div>
            <NDivider style="margin: 12px 0" />
            <div class="project-info">
              <p class="project-desc">{{ projectDesc }}</p>
              <div class="project-stats">
                <div v-for="item in projectStats" :key="item.label" class="project-stat-item">
                  <NIcon size="16" :color="item.color"><component :is="item.icon" /></NIcon>
                  <span>{{ item.label }}</span>
                </div>
              </div>
            </div>
          </template>
        </NCard>
      </NGi>
    </NGrid>
  </div>
</template>

<style scoped>
.dashboard { display: grid; gap: 16px; }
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
body.dark-theme .changelog-list { color: rgba(255, 255, 255, 0.55); }
.author-card .panel-body { gap: 0; }
.author-content { display: flex; gap: 14px; align-items: flex-start; }
.author-avatar { flex-shrink: 0; }
.author-info { flex: 1; min-width: 0; }
.author-name { margin: 0 0 6px; font-size: 16px; font-weight: 600; color: #111827; }
.author-desc { margin: 0; font-size: 13px; line-height: 1.55; color: #6b7280; }
.author-links { margin-top: 10px; }
.author-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 10px;
  border-radius: 8px;
  background: #f3f4f6;
  color: #374151;
  font-size: 12px;
  text-decoration: none;
  cursor: pointer;
  transition: background 0.2s;
}
.author-link:hover { background: #e5e7eb; }
.wechat-info { display: flex; align-items: center; gap: 8px; font-size: 14px; color: #111827; }
.project-desc { margin: 0 0 12px; font-size: 13px; line-height: 1.6; color: #4b5563; }
.project-stats { display: flex; flex-wrap: wrap; gap: 14px; }
.project-stat-item { display: flex; align-items: center; gap: 6px; font-size: 12px; color: #6b7280; }
body.dark-theme .author-name { color: rgba(255, 255, 255, 0.9); }
body.dark-theme .author-desc,
body.dark-theme .project-desc,
body.dark-theme .project-stat-item { color: rgba(255, 255, 255, 0.55); }
body.dark-theme .author-link { background: rgba(255, 255, 255, 0.08); color: rgba(255, 255, 255, 0.75); }
body.dark-theme .author-link:hover { background: rgba(255, 255, 255, 0.12); }
body.dark-theme .wechat-info { color: rgba(255, 255, 255, 0.85); }
@media (max-width: 768px) {
  .author-content { flex-direction: column; align-items: center; text-align: center; }
  .author-links :deep(.n-space) { justify-content: center; }
  .project-stats { justify-content: center; }
}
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

/* 中间两卡固定 250px，日志区独立滚动，避免内容溢出叠到下方卡片 */
.middle-section,
.bottom-section {
  width: 100%;
}

.middle-section :deep(.n-gi) {
  display: flex;
  max-height: 250px;
  overflow: hidden;
}

.bottom-section :deep(.n-gi) {
  display: flex;
}

.shortcuts-card,
.changelog-card {
  width: 100%;
  height: 250px;
  max-height: 250px;
  border-radius: 12px;
  overflow: hidden;
}

.system-card,
.author-card {
  width: 100%;
  height: 100%;
  border-radius: 12px;
}

.shortcuts-card :deep(.n-card__content) {
  height: 198px;
  max-height: 198px;
  box-sizing: border-box;
  overflow: hidden;
}

.changelog-card :deep(.n-card__content) {
  height: 198px !important;
  max-height: 198px !important;
  box-sizing: border-box;
  overflow: hidden !important;
  padding: 8px 12px 12px !important;
}

.panel-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
}
.panel-card-tip {
  font-size: 11px;
  font-weight: 400;
  color: #9ca3af;
}

.shortcuts-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  grid-template-rows: repeat(2, 1fr);
  gap: 6px;
  height: 100%;
}
.shortcut-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 6px 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
}
.shortcut-item:hover { background: #f3f4f6; }
body.dark-theme .shortcut-item:hover { background: rgba(255, 255, 255, 0.08); }
.shortcut-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 4px;
}
.shortcut-name {
  font-size: 12px;
  font-weight: 500;
  color: #374151;
}
body.dark-theme .shortcut-name { color: #ffffffa6; }

.changelog-scroll {
  height: 178px;
  max-height: 178px;
  overflow-x: hidden;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding-right: 4px;
}
.changelog-timeline { margin-top: 0; }
.changelog-timeline :deep(.n-timeline-item-content) { font-size: 13px; }
.changelog-list {
  margin: 0;
  padding-left: 16px;
  color: #6b7280;
  font-size: 13px;
  line-height: 1.5;
}
.changelog-list li { margin-bottom: 4px; }
.changelog-list li:last-child { margin-bottom: 0; }

.info-list {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 10px;
}
.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
  line-height: 1.4;
}
.info-label {
  flex-shrink: 0;
  color: #6b7280;
}
.info-value {
  color: #111827;
  text-align: right;
  word-break: break-word;
}
body.dark-theme .info-label { color: rgba(255, 255, 255, 0.55); }
body.dark-theme .info-value { color: rgba(255, 255, 255, 0.88); }
body.dark-theme .panel-card-tip { color: rgba(255, 255, 255, 0.45); }
body.dark-theme .stat-card :deep(.n-card) { background: #18181c; }

@media (max-width: 1100px) {
  .stat-cards { grid-template-columns: repeat(2, 1fr); }
  .shortcuts-grid { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 768px) {
  .welcome-section { grid-template-columns: 1fr; }
  .stat-cards { grid-template-columns: 1fr; }
  .shortcuts-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
