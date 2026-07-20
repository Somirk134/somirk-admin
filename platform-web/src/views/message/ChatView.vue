<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import {
  NAvatar,
  NButton,
  NCard,
  NEmpty,
  NIcon,
  NInput,
  NModal,
  NSpin,
  NTransfer,
  useMessage
} from 'naive-ui'
import { AddOutline, ContractOutline, ExpandOutline, SearchOutline } from '@vicons/ionicons5'
import { chatApi, type ChatGroup, type ChatGroupMessage, type ChatMessage, type ChatUser } from '@/api/message'
import ChatInputBar from './ChatInputBar.vue'

const message = useMessage()
const currentUserId = 'u-1'

const cardWidth = ref(parseInt(localStorage.getItem('chat-card-width') || '1000', 10))
const cardHeight = ref(parseInt(localStorage.getItem('chat-card-height') || '600', 10))
const sidebarWidth = ref(parseInt(localStorage.getItem('chat-sidebar-width') || '280', 10))

const searchKeyword = ref('')
const chatMode = ref<'private' | 'group'>('private')
const users = ref<ChatUser[]>([])
const groups = ref<ChatGroup[]>([])
const selectedUser = ref<ChatUser | null>(null)
const selectedGroup = ref<ChatGroup | null>(null)

const messages = ref<ChatMessage[]>([])
const groupMessages = ref<ChatGroupMessage[]>([])
const inputContent = ref('')
const groupInputContent = ref('')
const loadingHistory = ref(false)
const messageListRef = ref<HTMLElement | null>(null)
const groupMessageListRef = ref<HTMLElement | null>(null)

const showCreateGroup = ref(false)
const isFullscreen = ref(false)
const newGroupName = ref('')
const newGroupMembers = ref<string[]>([])
const userOptions = computed(() => users.value.map(user => ({ label: user.nickname, value: user.id })))

const filteredUsers = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) return users.value
  return users.value.filter(user => user.nickname.toLowerCase().includes(keyword) || user.username.toLowerCase().includes(keyword))
})

const filteredGroups = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) return groups.value
  return groups.value.filter(group => group.name.toLowerCase().includes(keyword))
})

function formatTime(time?: string) {
  if (!time) return ''
  const date = new Date(time)
  if (Number.isNaN(date.getTime())) return ''
  const now = new Date()
  const isToday = date.toDateString() === now.toDateString()
  if (isToday) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  return date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

function formatListTime(time?: string) {
  if (!time) return ''
  const date = new Date(time)
  if (Number.isNaN(date.getTime())) return ''

  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const yesterday = new Date(today.getTime() - 24 * 60 * 60 * 1000)
  const weekStart = new Date(today.getTime() - today.getDay() * 24 * 60 * 60 * 1000)
  const targetDay = new Date(date.getFullYear(), date.getMonth(), date.getDate())

  if (targetDay.getTime() === today.getTime()) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  }
  if (targetDay.getTime() === yesterday.getTime()) return '昨天'
  if (targetDay.getTime() >= weekStart.getTime()) {
    const weekDays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
    return weekDays[date.getDay()]
  }
  if (date.getFullYear() === now.getFullYear()) {
    return `${(date.getMonth() + 1).toString().padStart(2, '0')}/${date.getDate().toString().padStart(2, '0')}`
  }
  return `${date.getFullYear()}/${(date.getMonth() + 1).toString().padStart(2, '0')}/${date.getDate().toString().padStart(2, '0')}`
}

function previewMessage(content?: string) {
  if (!content) return ''
  return content.length > 20 ? `${content.slice(0, 20)}...` : content
}

function startResize(event: MouseEvent) {
  event.preventDefault()
  const startX = event.clientX
  const startWidth = sidebarWidth.value

  const onMouseMove = (e: MouseEvent) => {
    const diff = e.clientX - startX
    sidebarWidth.value = Math.min(Math.max(startWidth + diff, 200), 400)
  }

  const onMouseUp = () => {
    localStorage.setItem('chat-sidebar-width', sidebarWidth.value.toString())
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

function startCardResize(event: MouseEvent) {
  event.preventDefault()
  const startX = event.clientX
  const startY = event.clientY
  const startWidth = cardWidth.value
  const startHeight = cardHeight.value

  const onMouseMove = (e: MouseEvent) => {
    const diffX = e.clientX - startX
    const diffY = e.clientY - startY
    cardWidth.value = Math.min(Math.max(startWidth + diffX, 700), window.innerWidth - 100)
    cardHeight.value = Math.min(Math.max(startHeight + diffY, 400), window.innerHeight - 150)
  }

  const onMouseUp = () => {
    localStorage.setItem('chat-card-width', cardWidth.value.toString())
    localStorage.setItem('chat-card-height', cardHeight.value.toString())
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }

  document.addEventListener('mousemove', onMouseMove)
  document.addEventListener('mouseup', onMouseUp)
  document.body.style.cursor = 'nwse-resize'
  document.body.style.userSelect = 'none'
}

function toggleFullscreen() {
  isFullscreen.value = !isFullscreen.value
}

async function loadUsers() {
  users.value = await chatApi.users()
}

async function loadGroups() {
  groups.value = await chatApi.groups()
}

async function loadPrivateMessages() {
  if (!selectedUser.value) return
  loadingHistory.value = true
  try {
    const res = await chatApi.history(selectedUser.value.id, { page: 1, pageSize: 100 })
    messages.value = res.records
    await scrollToBottom()
  } finally {
    loadingHistory.value = false
  }
}

async function loadGroupMessages() {
  if (!selectedGroup.value?.id) return
  loadingHistory.value = true
  try {
    const res = await chatApi.groupMessages(selectedGroup.value.id, { page: 1, pageSize: 100 })
    groupMessages.value = res.records
    await scrollToBottom(true)
  } finally {
    loadingHistory.value = false
  }
}

async function scrollToBottom(isGroup = false) {
  await nextTick()
  const el = isGroup ? groupMessageListRef.value : messageListRef.value
  if (el) el.scrollTop = el.scrollHeight
}

function selectUser(user: ChatUser) {
  selectedUser.value = user
  selectedGroup.value = null
  loadPrivateMessages()
}

function selectGroup(group: ChatGroup) {
  selectedGroup.value = group
  selectedUser.value = null
  loadGroupMessages()
}

async function handleSend() {
  if (!selectedUser.value || !inputContent.value.trim()) return
  await chatApi.send({ receiverId: selectedUser.value.id, content: inputContent.value.trim() })
  inputContent.value = ''
  await loadPrivateMessages()
  await loadUsers()
}

async function handleGroupSend() {
  if (!selectedGroup.value?.id || !groupInputContent.value.trim()) return
  await chatApi.sendGroupMessage(selectedGroup.value.id, { content: groupInputContent.value.trim() })
  groupInputContent.value = ''
  await loadGroupMessages()
  await loadGroups()
}

async function handleCreateGroup() {
  if (!newGroupName.value.trim() || newGroupMembers.value.length === 0) return
  await chatApi.createGroup({ name: newGroupName.value.trim(), memberIds: newGroupMembers.value })
  message.success('群聊创建成功')
  showCreateGroup.value = false
  newGroupName.value = ''
  newGroupMembers.value = []
  await loadGroups()
}

watch(chatMode, () => {
  selectedUser.value = null
  selectedGroup.value = null
  messages.value = []
  groupMessages.value = []
})

onMounted(async () => {
  await Promise.all([loadUsers(), loadGroups()])
})
</script>

<template>
  <div class="page-container chat-page">
    <NCard
      class="chat-card"
      :class="{ 'chat-fullscreen': isFullscreen }"
      :style="{ width: `${cardWidth}px`, height: `${cardHeight}px` }"
      :content-style="{ padding: 0, height: '100%', display: 'flex', flexDirection: 'column', overflow: 'hidden' }"
    >
      <div class="card-resize-handle" @mousedown="startCardResize" />

      <div class="chat-wrapper">
        <aside class="chat-sidebar" :style="{ width: `${sidebarWidth}px` }">
          <div class="sidebar-header">
            <NInput v-model:value="searchKeyword" placeholder="搜索" clearable size="small">
              <template #prefix><NIcon><SearchOutline /></NIcon></template>
            </NInput>
          </div>

          <div class="sidebar-tabs">
            <div class="tab-item" :class="{ active: chatMode === 'private' }" @click="chatMode = 'private'">私聊</div>
            <div class="tab-item" :class="{ active: chatMode === 'group' }" @click="chatMode = 'group'">群聊</div>
            <NButton v-if="chatMode === 'group'" text size="small" type="primary" @click="showCreateGroup = true">
              <template #icon><NIcon><AddOutline /></NIcon></template>
            </NButton>
          </div>

          <div v-if="chatMode === 'private'" class="contact-list">
            <div
              v-for="user in filteredUsers"
              :key="user.id"
              class="contact-item"
              :class="{ active: selectedUser?.id === user.id && !selectedGroup, blocked: user.isBlocked }"
              @click="selectUser(user)"
            >
              <NAvatar round size="small">{{ user.nickname?.charAt(0) || 'U' }}</NAvatar>
              <div class="contact-info">
                <div class="contact-header">
                  <span class="contact-name">{{ user.nickname }}</span>
                  <span v-if="user.lastMessageTime" class="contact-time">{{ formatListTime(user.lastMessageTime) }}</span>
                </div>
                <div v-if="user.lastMessage" class="contact-last-msg">{{ previewMessage(user.lastMessage) }}</div>
                <div v-else class="contact-last-msg"><span class="no-message">暂无消息</span></div>
              </div>
            </div>
            <NEmpty v-if="filteredUsers.length === 0" description="暂无联系人" size="small" />
          </div>

          <div v-else class="contact-list">
            <div
              v-for="group in filteredGroups"
              :key="group.id"
              class="contact-item"
              :class="{ active: selectedGroup?.id === group.id }"
              @click="selectGroup(group)"
            >
              <NAvatar round size="small" :style="{ background: '#18a058' }">{{ group.name?.charAt(0) || 'G' }}</NAvatar>
              <div class="contact-info">
                <div class="contact-header">
                  <span class="contact-name">{{ group.name }}</span>
                  <span v-if="group.lastMessageTime" class="contact-time">{{ formatListTime(group.lastMessageTime) }}</span>
                  <span v-else class="member-count-badge">{{ group.memberCount }}人</span>
                </div>
                <div v-if="group.lastMessage" class="contact-last-msg">{{ previewMessage(group.lastMessage) }}</div>
                <div v-else class="contact-last-msg"><span class="no-message">暂无消息</span></div>
              </div>
            </div>
            <NEmpty v-if="filteredGroups.length === 0" description="暂无群聊" size="small" />
          </div>
        </aside>

        <div class="resize-handle" @mousedown="startResize" />

        <main class="chat-main">
          <div v-if="selectedUser && !selectedGroup" class="chat-session">
            <div class="chat-header">
              <NAvatar round>{{ selectedUser.nickname?.charAt(0) || 'U' }}</NAvatar>
              <div class="chat-header-info">
                <div class="chat-header-name">{{ selectedUser.nickname }}</div>
                <div class="chat-header-status"><span class="online">在线</span></div>
              </div>
              <div class="chat-header-actions">
                <NButton quaternary circle :title="isFullscreen ? '退出全屏' : '全屏聊天'" @click="toggleFullscreen">
                  <template #icon>
                    <NIcon size="18">
                      <ContractOutline v-if="isFullscreen" />
                      <ExpandOutline v-else />
                    </NIcon>
                  </template>
                </NButton>
              </div>
            </div>

            <div ref="messageListRef" class="message-list">
              <div v-if="loadingHistory" class="loading-more">
                <NSpin size="small" />
              </div>
              <div
                v-for="msg in messages"
                :key="msg.id"
                class="message-item"
                :class="{ 'message-self': msg.senderId === currentUserId }"
              >
                <NAvatar round size="small">{{ msg.senderName?.charAt(0) || 'U' }}</NAvatar>
                <div class="message-content">
                  <div class="message-bubble">{{ msg.content }}</div>
                  <div class="message-time">{{ formatTime(msg.sendTime) }}</div>
                </div>
              </div>
              <NEmpty v-if="messages.length === 0 && !loadingHistory" description="暂无消息" />
            </div>

            <ChatInputBar v-model="inputContent" show-quick-reply @send="handleSend" />
          </div>

          <div v-else-if="selectedGroup" class="chat-session">
            <div class="chat-header">
              <NAvatar round :style="{ background: '#18a058' }">{{ selectedGroup.name?.charAt(0) || 'G' }}</NAvatar>
              <div class="chat-header-info">
                <div class="chat-header-name">{{ selectedGroup.name }}</div>
                <div class="chat-header-status"><span class="member-count">{{ selectedGroup.memberCount }}人</span></div>
              </div>
              <div class="chat-header-actions">
                <NButton quaternary circle :title="isFullscreen ? '退出全屏' : '全屏聊天'" @click="toggleFullscreen">
                  <template #icon>
                    <NIcon size="18">
                      <ContractOutline v-if="isFullscreen" />
                      <ExpandOutline v-else />
                    </NIcon>
                  </template>
                </NButton>
              </div>
            </div>

            <div ref="groupMessageListRef" class="message-list">
              <div v-if="loadingHistory" class="loading-more">
                <NSpin size="small" />
              </div>
              <div
                v-for="msg in groupMessages"
                :key="msg.id"
                class="message-item"
                :class="{ 'message-self': msg.senderId === currentUserId }"
              >
                <NAvatar round size="small">{{ msg.senderName?.charAt(0) || 'U' }}</NAvatar>
                <div class="message-content">
                  <div v-if="msg.senderId !== currentUserId" class="message-sender">{{ msg.senderName }}</div>
                  <div class="message-bubble">{{ msg.content }}</div>
                  <div class="message-time">{{ formatTime(msg.sendTime) }}</div>
                </div>
              </div>
              <NEmpty v-if="groupMessages.length === 0 && !loadingHistory" description="暂无消息" />
            </div>

            <ChatInputBar v-model="groupInputContent" @send="handleGroupSend" />
          </div>

          <div v-else class="chat-empty">
            <NEmpty description="选择一个联系人或群聊开始聊天" />
          </div>
        </main>
      </div>
    </NCard>

    <NModal v-model:show="showCreateGroup" preset="card" title="创建群聊" style="width: 500px">
      <div class="create-group-form">
        <div class="form-row">
          <span class="form-label">群名称</span>
          <NInput v-model:value="newGroupName" placeholder="请输入群名称" maxlength="20" />
        </div>
        <div class="form-row">
          <span class="form-label">选择成员</span>
          <NTransfer v-model:value="newGroupMembers" :options="userOptions" source-filterable style="height: 300px" />
        </div>
      </div>
      <template #footer>
        <NButton @click="showCreateGroup = false">取消</NButton>
        <NButton type="primary" :disabled="!newGroupName.trim() || newGroupMembers.length === 0" @click="handleCreateGroup">创建</NButton>
      </template>
    </NModal>
  </div>
</template>

<style scoped>
.chat-page {
  height: calc(100vh - 138px);
  margin: -20px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.chat-card {
  min-width: 700px;
  min-height: 400px;
  max-width: calc(100vw - 100px);
  max-height: calc(100vh - 120px);
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.chat-card :deep(.n-card__content) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.card-resize-handle {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 16px;
  height: 16px;
  cursor: nwse-resize;
  z-index: 10;
}

.card-resize-handle::before {
  content: '';
  position: absolute;
  right: 3px;
  bottom: 3px;
  width: 8px;
  height: 8px;
  border-right: 2px solid #ccc;
  border-bottom: 2px solid #ccc;
}

.card-resize-handle:hover::before {
  border-color: #18a058;
}

.chat-fullscreen {
  position: fixed !important;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  width: 100vw !important;
  height: 100vh !important;
  max-width: 100vw !important;
  max-height: 100vh !important;
  margin: 0;
  border-radius: 0;
  z-index: 1000;
}

.chat-fullscreen .card-resize-handle {
  display: none;
}

.chat-wrapper {
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}

.chat-sidebar {
  min-width: 200px;
  max-width: 400px;
  min-height: 0;
  border-right: 1px solid #e8e8e8;
  display: flex;
  flex-direction: column;
  background: #fafafa;
  flex-shrink: 0;
  overflow: hidden;
}

.resize-handle {
  width: 4px;
  background: transparent;
  cursor: col-resize;
  flex-shrink: 0;
  transition: background 0.2s;
  position: relative;
}

.resize-handle::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 2px;
  height: 30px;
  background: #ddd;
  border-radius: 2px;
  opacity: 0;
  transition: opacity 0.2s;
}

.resize-handle:hover {
  background: #e8e8e8;
}

.resize-handle:hover::after {
  opacity: 1;
}

.sidebar-header {
  padding: 16px;
  border-bottom: 1px solid #e8e8e8;
  background: #fff;
}

.sidebar-tabs {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  border-bottom: 1px solid #e8e8e8;
  gap: 4px;
}

.tab-item {
  padding: 6px 16px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}

.tab-item:hover {
  color: #18a058;
}

.tab-item.active {
  background: #e8f5e9;
  color: #18a058;
  font-weight: 500;
}

.contact-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.contact-item {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  gap: 12px;
  cursor: pointer;
  transition: background 0.2s;
}

.contact-item:hover {
  background: #f0f0f0;
}

.contact-item.active {
  background: #e8f5e9;
}

.contact-info {
  flex: 1;
  min-width: 0;
}

.contact-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.contact-name {
  font-size: 14px;
  font-weight: 500;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.contact-time {
  font-size: 11px;
  color: #333;
  flex-shrink: 0;
}

.contact-last-msg {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.contact-last-msg .no-message {
  color: #ccc;
  font-style: italic;
}

.member-count-badge {
  font-size: 11px;
  color: #999;
  background: #f0f0f0;
  padding: 1px 6px;
  border-radius: 10px;
}

.chat-main {
  flex: 1 1 0;
  display: flex;
  flex-direction: column;
  background: #f5f7fa;
  min-width: 0;
  min-height: 0;
  overflow: hidden;
}

.chat-session {
  flex: 1 1 0;
  min-height: 0;
  display: grid;
  grid-template-rows: auto minmax(0, 1fr) auto;
  overflow: hidden;
}

.chat-header {
  display: flex;
  align-items: center;
  padding: 12px 20px;
  border-bottom: 1px solid #e8e8e8;
  gap: 12px;
  background: #fff;
  flex-shrink: 0;
}

.chat-header-info {
  flex: 1;
}

.chat-header-actions {
  display: flex;
  gap: 4px;
}

.chat-header-name {
  font-size: 16px;
  font-weight: 500;
}

.chat-header-status {
  font-size: 12px;
}

.chat-header-status .online {
  color: #18a058;
}

.member-count {
  color: #999;
  font-size: 12px;
}

.message-list {
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 20px;
  background: #f5f7fa;
}

.loading-more {
  text-align: center;
  padding: 10px;
}

.message-item {
  display: flex;
  gap: 12px;
  max-width: 70%;
  width: fit-content;
  margin-bottom: 16px;
}

.message-item.message-self {
  flex-direction: row-reverse;
  margin-left: auto;
}

.message-item :deep(.n-avatar) {
  flex-shrink: 0;
}

.message-content {
  display: flex;
  flex-direction: column;
  min-width: 0;
  max-width: 100%;
}

.message-self .message-content {
  align-items: flex-end;
}

.message-sender {
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}

.message-bubble {
  display: inline-block;
  width: max-content;
  max-width: 100%;
  padding: 10px 14px;
  background: #fff;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.5;
  word-break: break-word;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.06);
}

.message-self .message-bubble {
  background: #18a058;
  color: #fff;
}

.message-time {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}

.chat-empty {
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
}

.create-group-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.create-group-form .form-row {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.create-group-form .form-label {
  font-size: 14px;
  color: #666;
}

body.dark-theme .chat-sidebar {
  background: #18181c;
  border-right-color: #3f3f46;
}

body.dark-theme .sidebar-header,
body.dark-theme .chat-header {
  background: #18181c;
  border-bottom-color: #3f3f46;
}

body.dark-theme .sidebar-tabs {
  border-bottom-color: #3f3f46;
}

body.dark-theme .contact-item:hover {
  background: #27272a;
}

body.dark-theme .contact-item.active {
  background: rgba(24, 160, 88, 0.15);
}

body.dark-theme .chat-main,
body.dark-theme .message-list,
body.dark-theme .chat-empty {
  background: #111114;
}

body.dark-theme .message-bubble {
  background: #27272a;
  color: #fff;
}

body.dark-theme .message-self .message-bubble {
  background: #18a058;
}
</style>
