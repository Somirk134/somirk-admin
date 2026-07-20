<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import { NButton, NIcon, NInput, NModal, NPopover, useMessage } from 'naive-ui'
import { FlashOutline, HappyOutline } from '@vicons/ionicons5'

const props = defineProps<{
  modelValue: string
  showQuickReply?: boolean
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
  send: []
}>()

const message = useMessage()
const inputRef = ref<InstanceType<typeof NInput> | null>(null)
const activeEmojiTab = ref(0)
const showQuickReplyEdit = ref(false)
const quickReplyEditText = ref('')

const defaultQuickReplies = [
  '你好，有什么可以帮助你的吗？',
  '好的，我知道了',
  '稍等，我确认一下',
  '收到，马上处理',
  '感谢你的反馈',
  '这个问题我需要核实一下，稍后回复你',
  '没问题，可以的',
  '抱歉，让你久等了',
  '请问还有其他问题吗？',
  '祝你工作顺利！'
]

const quickReplies = ref<string[]>(
  JSON.parse(localStorage.getItem('chat-quick-replies') || 'null') || defaultQuickReplies
)

const emojiGroups = [
  {
    icon: '😀',
    emojis: ['😀', '😁', '😂', '🤣', '😃', '😄', '😅', '😆', '😉', '😊', '😋', '😎', '😍', '🥰', '😘', '🙂', '🤗', '🤔', '😐', '😏', '😣', '😮', '😴', '😌', '😛', '😜', '😝', '😒', '😔', '🙃', '😲']
  },
  {
    icon: '😢',
    emojis: ['😤', '😠', '😡', '😈', '👿', '💀', '🤡', '👻', '👽', '🤖', '💔', '❤️', '🧡', '💛', '💚', '💙', '💜', '🖤', '🤍', '🤎']
  },
  {
    icon: '👋',
    emojis: ['👋', '👌', '✌️', '🤞', '🤟', '👍', '👎', '✊', '👊', '👏', '🙌', '🤝', '🙏', '💪', '👀']
  },
  {
    icon: '🍎',
    emojis: ['🍎', '🍊', '🍋', '🍌', '🍉', '🍇', '🍓', '🍒', '🍑', '🥭', '🍍', '🍔', '🍟', '🍕', '🌭', '🍿', '🧁', '🍰', '☕', '🍵']
  }
]

function updateValue(value: string) {
  emit('update:modelValue', value)
}

function insertEmoji(emoji: string) {
  updateValue(props.modelValue + emoji)
  nextTick(() => inputRef.value?.focus())
}

function insertQuickReply(text: string) {
  updateValue(text)
  nextTick(() => inputRef.value?.focus())
}

function handleSend() {
  if (!props.modelValue.trim()) return
  emit('send')
}

watch(showQuickReplyEdit, value => {
  if (value) quickReplyEditText.value = quickReplies.value.join('\n')
})

function saveQuickReplies() {
  const lines = quickReplyEditText.value
    .split('\n')
    .map(item => item.trim())
    .filter(Boolean)
    .slice(0, 20)
  quickReplies.value = lines
  localStorage.setItem('chat-quick-replies', JSON.stringify(lines))
  showQuickReplyEdit.value = false
  message.success('快捷语保存成功')
}

function resetQuickReplies() {
  quickReplyEditText.value = defaultQuickReplies.join('\n')
}
</script>

<template>
  <div class="chat-input">
    <div class="input-toolbar">
      <NPopover trigger="click" placement="top-start" :show-arrow="false">
        <template #trigger>
          <NButton quaternary circle>
            <template #icon><NIcon size="20"><HappyOutline /></NIcon></template>
          </NButton>
        </template>
        <div class="emoji-panel">
          <div class="emoji-tabs">
            <span
              v-for="(group, idx) in emojiGroups"
              :key="idx"
              class="emoji-tab"
              :class="{ active: activeEmojiTab === idx }"
              @click="activeEmojiTab = idx"
            >
              {{ group.icon }}
            </span>
          </div>
          <div class="emoji-list">
            <span
              v-for="emoji in emojiGroups[activeEmojiTab].emojis"
              :key="emoji"
              class="emoji-item"
              @click="insertEmoji(emoji)"
            >
              {{ emoji }}
            </span>
          </div>
        </div>
      </NPopover>

      <NPopover v-if="showQuickReply" trigger="click" placement="top-start" :show-arrow="false">
        <template #trigger>
          <NButton quaternary circle title="快捷语">
            <template #icon><NIcon size="20"><FlashOutline /></NIcon></template>
          </NButton>
        </template>
        <div class="quick-reply-panel">
          <div class="quick-reply-header">
            <span>常用快捷语</span>
            <NButton text size="small" @click="showQuickReplyEdit = true">管理</NButton>
          </div>
          <div class="quick-reply-list">
            <div
              v-for="(item, idx) in quickReplies"
              :key="idx"
              class="quick-reply-item"
              @click="insertQuickReply(item)"
            >
              {{ item }}
            </div>
          </div>
        </div>
      </NPopover>
    </div>

    <div class="input-area">
      <NInput
        ref="inputRef"
        :value="modelValue"
        type="textarea"
        placeholder="输入消息，按Enter发送"
        :rows="2"
        @update:value="updateValue"
        @keydown.enter.exact.prevent="handleSend"
      />
    </div>

    <NButton type="primary" :disabled="!modelValue.trim()" @click="handleSend">发送</NButton>
  </div>

  <NModal v-model:show="showQuickReplyEdit" preset="card" title="管理快捷语" style="width: 500px">
    <div class="quick-reply-edit">
      <div class="edit-tip">每行一条快捷语，最多20条</div>
      <NInput v-model:value="quickReplyEditText" type="textarea" placeholder="请输入快捷语，每行一条" :rows="10" />
    </div>
    <template #footer>
      <NButton @click="resetQuickReplies">恢复默认</NButton>
      <NButton @click="showQuickReplyEdit = false">取消</NButton>
      <NButton type="primary" @click="saveQuickReplies">保存</NButton>
    </template>
  </NModal>
</template>

<style scoped>
.chat-input {
  display: flex;
  gap: 12px;
  padding: 16px 20px;
  background: #f5f7fa;
  border-top: 1px solid #e8e8e8;
  align-items: flex-end;
}

.input-toolbar {
  display: flex;
  gap: 4px;
  padding-bottom: 4px;
}

.input-area {
  flex: 1;
}

.emoji-panel {
  width: 320px;
}

.emoji-tabs {
  display: flex;
  gap: 4px;
  padding-bottom: 8px;
  border-bottom: 1px solid #e8e8e8;
  margin-bottom: 8px;
}

.emoji-tab {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  cursor: pointer;
  border-radius: 6px;
}

.emoji-tab:hover,
.emoji-tab.active {
  background: #e8f5e9;
}

.emoji-list {
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 4px;
  max-height: 200px;
  overflow-y: auto;
}

.emoji-item {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  cursor: pointer;
  border-radius: 6px;
}

.emoji-item:hover {
  background: #f0f0f0;
  transform: scale(1.15);
}

.quick-reply-panel {
  width: 280px;
}

.quick-reply-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 8px;
  border-bottom: 1px solid #e8e8e8;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 500;
}

.quick-reply-list {
  max-height: 250px;
  overflow-y: auto;
}

.quick-reply-item {
  padding: 8px 12px;
  font-size: 13px;
  color: #666;
  cursor: pointer;
  border-radius: 6px;
  line-height: 1.5;
}

.quick-reply-item:hover {
  background: #f0f0f0;
  color: #18a058;
}

.quick-reply-edit .edit-tip {
  font-size: 12px;
  color: #999;
  margin-bottom: 8px;
}

body.dark-theme .chat-input {
  background: #111114;
  border-top-color: #3f3f46;
}
</style>
