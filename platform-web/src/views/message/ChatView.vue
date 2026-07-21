<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import {
  NAvatar,
  NCheckbox,
  NButton,
  NCard,
  NEmpty,
  NIcon,
  NInput,
  NModal,
  NPopconfirm,
  NSpin,
  NSpace,
  NTag,
  NTransfer,
  useMessage
} from 'naive-ui'
import { AddOutline, ContractOutline, ExpandOutline, PeopleOutline, SearchOutline } from '@vicons/ionicons5'
import { chatApi, type ChatGroup, type ChatGroupMember, type ChatGroupMessage, type ChatMessage, type ChatUser } from '@/api/message'
import { useSessionStore } from '@/stores/session'
import { messageWs, type MessageWsEnvelope } from '@/utils/message-ws'
import ChatInputBar from './ChatInputBar.vue'

const message = useMessage()
const session = useSessionStore()
const currentUserId = computed(() => session.session?.user.id ?? '')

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
const showStartPrivateChat = ref(false)
const showGroupMembers = ref(false)
const isFullscreen = ref(false)
const groupMembers = ref<ChatGroupMember[]>([])
const addMemberIds = ref<string[]>([])
const loadingMembers = ref(false)
const newGroupName = ref('')
const newGroupMembers = ref<string[]>([])
const memberSearch = ref('')
const privateUserSearch = ref('')
const creatingGroup = ref(false)
const addMemberOptions = computed(() => {
  const existing = new Set(groupMembers.value.map(member => member.userId))
  return users.value
    .filter(user => !existing.has(user.id))
    .map(user => ({ label: user.nickname, value: user.id }))
})
const isGroupOwner = computed(() => selectedGroup.value?.ownerId === currentUserId.value)
const isGroupAdmin = computed(() => {
  const me = groupMembers.value.find(member => member.userId === currentUserId.value)
  return isGroupOwner.value || (me?.role ?? 0) >= 1
})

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

const filteredPickUsers = computed(() => {
  const keyword = memberSearch.value.trim().toLowerCase()
  if (!keyword) return users.value
  return users.value.filter(user =>
    user.nickname.toLowerCase().includes(keyword) || user.username.toLowerCase().includes(keyword))
})

const filteredPickPrivateUsers = computed(() => {
  const keyword = privateUserSearch.value.trim().toLowerCase()
  if (!keyword) return users.value
  return users.value.filter(user =>
    user.nickname.toLowerCase().includes(keyword) || user.username.toLowerCase().includes(keyword))
})

const searchPlaceholder = computed(() =>
  chatMode.value === 'group' ? '搜索群名称' : '搜索昵称或用户名')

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

async function loadPrivateMessages(silent = false) {
  if (!selectedUser.value) return
  if (!silent) loadingHistory.value = true
  try {
    const res = await chatApi.history(selectedUser.value.id, { page: 1, pageSize: 100 })
    messages.value = res.records
    if (!silent) await scrollToBottom()
  } finally {
    if (!silent) loadingHistory.value = false
  }
}

async function loadGroupMessages(silent = false) {
  if (!selectedGroup.value?.id) return
  if (!silent) loadingHistory.value = true
  try {
    const res = await chatApi.groupMessages(selectedGroup.value.id, { page: 1, pageSize: 100 })
    groupMessages.value = res.records
    if (!silent) await scrollToBottom(true)
  } finally {
    if (!silent) loadingHistory.value = false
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
  const content = inputContent.value.trim()
  inputContent.value = ''
  if (messageWs.isConnected()) {
    messageWs.sendChat(selectedUser.value.id, content)
  } else {
    await chatApi.send({ receiverId: selectedUser.value.id, content })
    await loadPrivateMessages(true)
  }
  await loadUsers()
}

async function handleGroupSend() {
  if (!selectedGroup.value?.id || !groupInputContent.value.trim()) return
  const content = groupInputContent.value.trim()
  groupInputContent.value = ''
  if (messageWs.isConnected()) {
    messageWs.sendGroupChat(selectedGroup.value.id, content)
  } else {
    await chatApi.sendGroupMessage(selectedGroup.value.id, { content })
    await loadGroupMessages(true)
  }
  await loadGroups()
}

async function openGroupMembers() {
  if (!selectedGroup.value?.id) return
  showGroupMembers.value = true
  loadingMembers.value = true
  try {
    groupMembers.value = await chatApi.groupMembers(selectedGroup.value.id)
  } finally {
    loadingMembers.value = false
  }
}

async function handleAddMembers() {
  if (!selectedGroup.value?.id || addMemberIds.value.length === 0) return
  await chatApi.addGroupMembers(selectedGroup.value.id, addMemberIds.value)
  message.success('成员已添加')
  addMemberIds.value = []
  await Promise.all([openGroupMembers(), loadGroups()])
}

async function handleRemoveMember(member: ChatGroupMember) {
  if (!selectedGroup.value?.id) return
  await chatApi.removeGroupMember(selectedGroup.value.id, member.userId)
  message.success('成员已移除')
  if (member.userId === currentUserId.value) {
    showGroupMembers.value = false
    selectedGroup.value = null
    await loadGroups()
    return
  }
  await Promise.all([openGroupMembers(), loadGroups()])
}

async function handleToggleAdmin(member: ChatGroupMember) {
  if (!selectedGroup.value?.id) return
  const admin = member.role < 1
  await chatApi.setGroupAdmin(selectedGroup.value.id, member.userId, admin)
  message.success(admin ? '已设为管理员' : '已取消管理员')
  await openGroupMembers()
}

function memberRoleLabel(member: ChatGroupMember) {
  if (member.owner) return '群主'
  if (member.role >= 1) return '管理员'
  return '成员'
}

function handleWsMessage(envelope: MessageWsEnvelope) {
  if (envelope.type === 'chat') {
    const msg = envelope.data as ChatMessage
    if (!msg?.id) return
    const peerId = msg.senderId === currentUserId.value ? msg.receiverId : msg.senderId
    if (selectedUser.value && peerId === selectedUser.value.id) {
      if (!messages.value.some(item => item.id === msg.id)) {
        messages.value = [...messages.value, msg]
        void scrollToBottom()
      }
    }
    void loadUsers()
    return
  }
  if (envelope.type === 'groupChat') {
    const msg = envelope.data as ChatGroupMessage
    if (!msg?.id) return
    if (selectedGroup.value?.id === msg.groupId) {
      if (!groupMessages.value.some(item => item.id === msg.id)) {
        groupMessages.value = [...groupMessages.value, msg]
        void scrollToBottom(true)
      }
    }
    void loadGroups()
  }
}

async function handleCreateGroup() {
  if (!newGroupName.value.trim() || newGroupMembers.value.length === 0) return
  creatingGroup.value = true
  try {
    const group = await chatApi.createGroup({
      name: newGroupName.value.trim(),
      memberIds: newGroupMembers.value
    })
    message.success('群聊创建成功')
    showCreateGroup.value = false
    resetCreateGroupForm()
    chatMode.value = 'group'
    await loadGroups()
    if (group.id) {
      const created = groups.value.find(item => item.id === group.id) ?? group
      selectGroup(created)
    }
  } finally {
    creatingGroup.value = false
  }
}

function resetCreateGroupForm() {
  newGroupName.value = ''
  newGroupMembers.value = []
  memberSearch.value = ''
}

function openCreateGroup() {
  chatMode.value = 'group'
  resetCreateGroupForm()
  showCreateGroup.value = true
}

function openStartPrivateChat() {
  chatMode.value = 'private'
  privateUserSearch.value = ''
  showStartPrivateChat.value = true
}

function startPrivateChat(user: ChatUser) {
  showStartPrivateChat.value = false
  privateUserSearch.value = ''
  selectUser(user)
}

function toggleCreateMember(userId: string) {
  setMemberChecked(userId, !isMemberPicked(userId))
}

function setMemberChecked(userId: string, checked: boolean) {
  if (checked) {
    if (!newGroupMembers.value.includes(userId)) {
      newGroupMembers.value = [...newGroupMembers.value, userId]
    }
  } else {
    newGroupMembers.value = newGroupMembers.value.filter(id => id !== userId)
  }
}

function isMemberPicked(userId: string) {
  return newGroupMembers.value.includes(userId)
}

watch(chatMode, () => {
  selectedUser.value = null
  selectedGroup.value = null
  messages.value = []
  groupMessages.value = []
})

let wsUnsubscribe: (() => void) | null = null

onMounted(async () => {
  if (!session.session?.authenticated) {
    await session.load()
  }
  messageWs.connect()
  wsUnsubscribe = messageWs.subscribe(handleWsMessage)
  await Promise.all([loadUsers(), loadGroups()])
})

onUnmounted(() => {
  wsUnsubscribe?.()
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
            <NInput v-model:value="searchKeyword" :placeholder="searchPlaceholder" clearable size="small">
              <template #prefix><NIcon><SearchOutline /></NIcon></template>
            </NInput>
          </div>

          <div class="sidebar-tabs">
            <div class="tab-group">
              <div class="tab-item tab-item-group" :class="{ active: chatMode === 'private' }" @click="chatMode = 'private'">
                私聊
                <button
                  v-show="chatMode === 'private'"
                  type="button"
                  class="create-group-btn"
                  title="发起私聊"
                  @click.stop="openStartPrivateChat"
                >
                  <NIcon size="16"><AddOutline /></NIcon>
                </button>
              </div>
              <div class="tab-item tab-item-group" :class="{ active: chatMode === 'group' }" @click="chatMode = 'group'">
                群聊
                <button
                  v-show="chatMode === 'group'"
                  type="button"
                  class="create-group-btn"
                  title="发起群聊"
                  @click.stop="openCreateGroup"
                >
                  <NIcon size="16"><AddOutline /></NIcon>
                </button>
              </div>
            </div>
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
                <div v-else class="contact-last-msg contact-username">@{{ user.username }}</div>
              </div>
            </div>
            <NEmpty v-if="filteredUsers.length === 0" description="未找到联系人" size="small">
              <template #extra>
                <NButton size="small" type="primary" @click="openStartPrivateChat">
                  <template #icon><NIcon><AddOutline /></NIcon></template>
                  发起私聊
                </NButton>
              </template>
            </NEmpty>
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
            <NEmpty v-if="filteredGroups.length === 0" description="暂无群聊" size="small">
              <template #extra>
                <NButton size="small" type="primary" @click="openCreateGroup">
                  <template #icon><NIcon><AddOutline /></NIcon></template>
                  发起群聊
                </NButton>
              </template>
            </NEmpty>
          </div>
        </aside>

        <div class="resize-handle" @mousedown="startResize" />

        <main class="chat-main">
          <div v-if="selectedUser && !selectedGroup" class="chat-session">
            <div class="chat-header">
              <NAvatar round>{{ selectedUser.nickname?.charAt(0) || 'U' }}</NAvatar>
              <div class="chat-header-info">
                <div class="chat-header-name">{{ selectedUser.nickname }}</div>
                <div class="chat-header-status">
                  <span :class="selectedUser.online ? 'online' : 'offline'">{{ selectedUser.online ? '在线' : '离线' }}</span>
                </div>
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
                <div class="chat-header-status">
                  <span class="member-count member-link" @click="openGroupMembers">{{ selectedGroup.memberCount }}人 · 成员管理</span>
                </div>
              </div>
              <div class="chat-header-actions">
                <NButton quaternary circle title="群成员" @click="openGroupMembers">
                  <template #icon><NIcon size="18"><PeopleOutline /></NIcon></template>
                </NButton>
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

    <NModal
      v-model:show="showStartPrivateChat"
      preset="card"
      title="发起私聊"
      style="width: 480px"
      @after-leave="privateUserSearch = ''"
    >
      <div class="start-private-form">
        <div class="start-private-tip">搜索系统内用户的昵称或登录名，选中即可开始聊天（无需加好友）</div>
        <NInput v-model:value="privateUserSearch" placeholder="输入昵称或用户名，如 demo" clearable>
          <template #prefix><NIcon><SearchOutline /></NIcon></template>
        </NInput>
        <div class="member-pick-list">
          <div
            v-for="user in filteredPickPrivateUsers"
            :key="user.id"
            class="member-pick-item"
            @click="startPrivateChat(user)"
          >
            <NAvatar round size="small">{{ user.nickname?.charAt(0) || 'U' }}</NAvatar>
            <div class="member-pick-info">
              <div class="member-pick-name">{{ user.nickname }}</div>
              <div class="member-pick-username">@{{ user.username }}</div>
            </div>
            <span v-if="user.online" class="member-online-dot" title="在线" />
            <NTag v-else size="small" :bordered="false">离线</NTag>
          </div>
          <NEmpty v-if="filteredPickPrivateUsers.length === 0" description="未找到匹配用户" size="small" />
        </div>
      </div>
    </NModal>

    <NModal
      v-model:show="showCreateGroup"
      preset="card"
      title="发起群聊"
      style="width: 520px"
      :mask-closable="!creatingGroup"
      @after-leave="resetCreateGroupForm"
    >
      <div class="create-group-form">
        <div class="form-row">
          <span class="form-label">群名称</span>
          <NInput v-model:value="newGroupName" placeholder="请输入群名称" maxlength="20" show-count />
        </div>
        <div class="form-row">
          <div class="form-label-row">
            <span class="form-label">选择成员</span>
            <span class="picked-count">已选 {{ newGroupMembers.length }} 人</span>
          </div>
          <NInput v-model:value="memberSearch" placeholder="搜索成员" clearable size="small">
            <template #prefix><NIcon><SearchOutline /></NIcon></template>
          </NInput>
          <div class="member-pick-list">
            <div
              v-for="user in filteredPickUsers"
              :key="user.id"
              class="member-pick-item"
              @click="toggleCreateMember(user.id)"
            >
              <NCheckbox
                :checked="isMemberPicked(user.id)"
                @click.stop
                @update:checked="(checked: boolean) => setMemberChecked(user.id, checked)"
              />
              <NAvatar round size="small">{{ user.nickname?.charAt(0) || 'U' }}</NAvatar>
              <div class="member-pick-info">
                <div class="member-pick-name">{{ user.nickname }}</div>
                <div class="member-pick-username">@{{ user.username }}</div>
              </div>
              <span v-if="user.online" class="member-online-dot" title="在线" />
            </div>
            <NEmpty v-if="filteredPickUsers.length === 0" description="没有可邀请的成员" size="small" />
          </div>
        </div>
      </div>
      <template #footer>
        <NButton :disabled="creatingGroup" @click="showCreateGroup = false">取消</NButton>
        <NButton
          type="primary"
          :loading="creatingGroup"
          :disabled="!newGroupName.trim() || newGroupMembers.length === 0"
          @click="handleCreateGroup"
        >
          创建群聊
        </NButton>
      </template>
    </NModal>

    <NModal v-model:show="showGroupMembers" preset="card" title="群成员管理" style="width: 520px">
      <NSpin :show="loadingMembers">
        <div class="group-member-list">
          <div v-for="member in groupMembers" :key="member.userId" class="group-member-item">
            <NAvatar round size="small">{{ member.nickname?.charAt(0) || 'U' }}</NAvatar>
            <div class="group-member-info">
              <div class="group-member-name">{{ member.nickname }}</div>
              <NTag size="small" :bordered="false">{{ memberRoleLabel(member) }}</NTag>
            </div>
            <NSpace v-if="isGroupAdmin && !member.owner && member.userId !== currentUserId" :wrap="false">
              <NButton v-if="isGroupOwner" text size="small" @click="handleToggleAdmin(member)">
                {{ member.role >= 1 ? '取消管理员' : '设为管理员' }}
              </NButton>
              <NPopconfirm @positive-click="handleRemoveMember(member)">
                <template #trigger>
                  <NButton text size="small" type="error">移除</NButton>
                </template>
                确认移除该成员？
              </NPopconfirm>
            </NSpace>
            <NButton
              v-else-if="member.userId === currentUserId && !member.owner"
              text
              size="small"
              type="error"
              @click="handleRemoveMember(member)"
            >
              退出群聊
            </NButton>
          </div>
        </div>
        <div v-if="isGroupAdmin" class="add-member-section">
          <div class="form-label">添加成员</div>
          <NTransfer v-model:value="addMemberIds" :options="addMemberOptions" source-filterable style="height: 220px" />
          <div class="add-member-actions">
            <NButton type="primary" :disabled="addMemberIds.length === 0" @click="handleAddMembers">添加</NButton>
          </div>
        </div>
      </NSpin>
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
}

.tab-group {
  display: flex;
  align-items: center;
  gap: 4px;
}

.tab-item {
  padding: 6px 16px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
  user-select: none;
}

.tab-item-group {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding-right: 8px;
}

.create-group-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  padding: 0;
  border: 1px solid #d9d9d9;
  border-radius: 4px;
  background: #fff;
  color: #18a058;
  cursor: pointer;
  transition: all 0.2s;
}

.create-group-btn:hover {
  border-color: #18a058;
  background: #e8f5e9;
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

.contact-username {
  color: #999;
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

.chat-header-status .offline {
  color: #999;
}

.member-link {
  cursor: pointer;
}

.member-link:hover {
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

.start-private-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.start-private-tip {
  font-size: 13px;
  color: #666;
  line-height: 1.5;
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

.form-label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.picked-count {
  font-size: 12px;
  color: #18a058;
}

.member-pick-list {
  margin-top: 8px;
  max-height: 280px;
  overflow-y: auto;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
}

.member-pick-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  cursor: pointer;
  transition: background 0.2s;
}

.member-pick-item:hover {
  background: #fafafa;
}

.member-pick-item + .member-pick-item {
  border-top: 1px solid #f5f5f5;
}

.member-pick-info {
  flex: 1;
  min-width: 0;
}

.member-pick-name {
  font-size: 14px;
  font-weight: 500;
}

.member-pick-username {
  font-size: 12px;
  color: #999;
}

.member-online-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #18a058;
  flex-shrink: 0;
}

body.dark-theme .member-pick-list {
  border-color: #3f3f46;
}

body.dark-theme .member-pick-item:hover {
  background: #27272a;
}

body.dark-theme .member-pick-item + .member-pick-item {
  border-top-color: #3f3f46;
}

body.dark-theme .create-group-btn {
  background: #18181c;
  border-color: #3f3f46;
  color: #63e2b7;
}

body.dark-theme .create-group-btn:hover {
  background: rgba(24, 160, 88, 0.15);
  border-color: #18a058;
}

.group-member-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 16px;
}

.group-member-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.group-member-info {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.group-member-name {
  font-size: 14px;
  font-weight: 500;
}

.add-member-section {
  border-top: 1px solid #f0f0f0;
  padding-top: 16px;
}

.add-member-actions {
  margin-top: 12px;
  text-align: right;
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
