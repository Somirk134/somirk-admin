<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NBadge, NButton, NEmpty, NIcon, NPopover, NSpin, NTag } from 'naive-ui'
import { NotificationsOutline } from '@vicons/ionicons5'
import { noticeApi, type NoticeInbox } from '@/api/message'
import { messageWs, type MessageWsEnvelope } from '@/utils/message-ws'

const router = useRouter()
const show = ref(false)
const loading = ref(false)
const unreadCount = ref(0)
const inbox = ref<NoticeInbox[]>([])

const badgeValue = computed(() => (unreadCount.value > 99 ? '99+' : unreadCount.value || undefined))

async function loadUnreadCount() {
  unreadCount.value = await noticeApi.unreadCount()
}

async function loadInbox() {
  loading.value = true
  try {
    const res = await noticeApi.myInbox({ page: 1, pageSize: 10 })
    inbox.value = res.records
  } finally {
    loading.value = false
  }
}

async function handleOpenChange(value: boolean) {
  show.value = value
  if (value) {
    await Promise.all([loadInbox(), loadUnreadCount()])
  }
}

async function handleRead(item: NoticeInbox) {
  if (item.isRead === 0) {
    await noticeApi.markRead(item.id)
    item.isRead = 1
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  }
}

function handleViewAll() {
  show.value = false
  router.push('/message/notice')
}

function noticeTypeLabel(type: number) {
  if (type === 2) return '公告'
  if (type === 3) return '提醒'
  return '通知'
}

function handleWsMessage(envelope: MessageWsEnvelope) {
  if (envelope.type === 'unread') {
    const data = envelope.data as { count?: number }
    if (typeof data.count === 'number') {
      unreadCount.value = data.count
    }
    return
  }
  if (envelope.type === 'notice') {
    const data = envelope.data as NoticeInbox
    if (data?.id) {
      inbox.value = [data, ...inbox.value.filter(item => item.id !== data.id)].slice(0, 10)
      if (data.isRead === 0) {
        unreadCount.value += 1
      }
    }
  }
}

let unsubscribe: (() => void) | null = null

onMounted(async () => {
  messageWs.connect()
  unsubscribe = messageWs.subscribe(handleWsMessage)
  await loadUnreadCount()
})

onUnmounted(() => {
  unsubscribe?.()
})
</script>

<template>
  <NPopover trigger="click" placement="bottom-end" :show="show" @update:show="handleOpenChange">
    <template #trigger>
      <div class="header-icon notice-bell" title="消息通知">
        <NBadge :value="badgeValue" :max="99" :offset="[-2, 2]">
          <NIcon size="20"><NotificationsOutline /></NIcon>
        </NBadge>
      </div>
    </template>

    <div class="notice-popover">
      <div class="notice-popover-header">
        <span>站内通知</span>
        <NButton text type="primary" size="tiny" @click="handleViewAll">查看全部</NButton>
      </div>

      <NSpin :show="loading">
        <div v-if="inbox.length > 0" class="notice-list">
          <div
            v-for="item in inbox"
            :key="item.id"
            class="notice-item"
            :class="{ unread: item.isRead === 0 }"
            @click="handleRead(item)"
          >
            <div class="notice-item-title">
              <NTag size="small" :bordered="false">{{ noticeTypeLabel(item.noticeType) }}</NTag>
              <span>{{ item.title }}</span>
            </div>
            <div class="notice-item-content">{{ item.content }}</div>
            <div class="notice-item-time">{{ item.createTime }}</div>
          </div>
        </div>
        <NEmpty v-else description="暂无通知" size="small" style="padding: 24px 0" />
      </NSpin>
    </div>
  </NPopover>
</template>

<style scoped>
.notice-bell {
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

.notice-bell:hover {
  background: #f3f4f6;
}

body.dark-theme .notice-bell {
  color: #ffffffa6;
}

body.dark-theme .notice-bell:hover {
  background: #27272a;
}

.notice-popover {
  width: 360px;
}

.notice-popover-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid #f0f0f0;
  font-weight: 600;
}

.notice-list {
  max-height: 360px;
  overflow-y: auto;
}

.notice-item {
  padding: 10px 4px;
  border-bottom: 1px solid #f5f5f5;
  cursor: pointer;
}

.notice-item:last-child {
  border-bottom: none;
}

.notice-item:hover {
  background: #fafafa;
}

.notice-item.unread .notice-item-title span {
  font-weight: 600;
}

.notice-item-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.notice-item-content {
  margin-top: 4px;
  font-size: 12px;
  color: #666;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-item-time {
  margin-top: 4px;
  font-size: 11px;
  color: #999;
}

body.dark-theme .notice-popover-header {
  border-bottom-color: #3f3f46;
}

body.dark-theme .notice-item {
  border-bottom-color: #3f3f46;
}

body.dark-theme .notice-item:hover {
  background: #27272a;
}
</style>
