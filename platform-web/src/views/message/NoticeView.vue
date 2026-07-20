<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NCheckbox,
  NCheckboxGroup,
  NDataTable,
  NDivider,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NPagination,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
  type DataTableColumns,
  type FormInst,
  type FormRules
} from 'naive-ui'
import { AddOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import { noticeApi, type NoticeChannelOption, type NoticeSendLog, type SysNotice } from '@/api/message'
import { systemApi } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'
import { shortId } from '@/utils/id'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const searchForm = reactive({ title: '', noticeType: null as number | null, status: null as number | null })
const noticeTypeOptions = [{ label: '通知', value: 1 }, { label: '公告', value: 2 }]
const statusOptions = [{ label: '草稿', value: 0 }, { label: '已发布', value: 1 }]

const channelOptions = ref<NoticeChannelOption[]>([])
const webhookExpanded = ref(false)

/** 与 mock 一致：始终展示站内信/邮件 + Webhook 子渠道；enabled 来自配置 */
const DEFAULT_CHANNELS: NoticeChannelOption[] = [
  { code: 'station', name: '站内信', enabled: true },
  { code: 'email', name: '邮件', enabled: false },
  { code: 'dingtalk', name: '钉钉', enabled: false },
  { code: 'feishu', name: '飞书', enabled: false },
  { code: 'wechat_work', name: '企业微信', enabled: false }
]

const mergedChannels = computed(() => {
  const byCode = new Map(channelOptions.value.map(item => [item.code, item]))
  return DEFAULT_CHANNELS.map(def => {
    const remote = byCode.get(def.code)
    return remote
      ? { ...def, name: remote.name || def.name, enabled: remote.enabled }
      : def
  })
})

const baseChannelOptions = computed(() => mergedChannels.value.filter(ch => ['station', 'email'].includes(ch.code)))
const webhookChannelOptions = computed(() =>
  mergedChannels.value.filter(ch => ['dingtalk', 'feishu', 'wechat_work'].includes(ch.code))
)

const tableData = ref<SysNotice[]>([])
const loading = ref(false)
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const userOptions = ref<Array<{ label: string; value: string }>>([])

const columns: DataTableColumns<SysNotice> = [
  {
    title: 'ID',
    key: 'id',
    width: 88,
    render: row =>
      h(NTooltip, null, {
        trigger: () => h('span', { class: 'mono-id' }, shortId(row.id)),
        default: () => row.id ?? '-'
      })
  },
  { title: '标题', key: 'title', ellipsis: { tooltip: true } },
  {
    title: '类型',
    key: 'noticeType',
    width: 100,
    render: row => {
      const map: Record<number, { text: string; type: 'info' | 'warning' }> = {
        1: { text: '通知', type: 'info' },
        2: { text: '公告', type: 'warning' }
      }
      const config = map[row.noticeType] ?? { text: '未知', type: 'info' as const }
      return h(NTag, { type: config.type, size: 'small' }, { default: () => config.text })
    }
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: row => h(NTag, { type: row.status === 1 ? 'success' : 'default', size: 'small' }, { default: () => (row.status === 1 ? '已发布' : '草稿') })
  },
  { title: '创建者', key: 'createName', width: 100 },
  { title: '创建时间', key: 'createTime', width: 180 },
  {
    title: '操作',
    key: 'actions',
    width: 360,
    fixed: 'right',
    render: row => {
      const buttons = [h(NButton, { size: 'small', onClick: () => handleView(row) }, { default: () => '查看' })]
      if (row.status === 1) {
        buttons.push(h(NButton, { size: 'small', onClick: () => handleShowSendLogs(row) }, { default: () => '通知记录' }))
        if (permission.can('message:notice:edit')) {
          buttons.push(h(NButton, { size: 'small', type: 'primary', onClick: () => handleResend(row) }, { default: () => '再次推送' }))
        }
      }
      if (permission.can('message:notice:edit')) {
        buttons.push(h(NButton, { size: 'small', onClick: () => handleEdit(row) }, { default: () => '编辑' }))
        if (row.status === 0) buttons.push(h(NButton, { size: 'small', onClick: () => handlePublish(row) }, { default: () => '发布' }))
      }
      if (permission.can('message:notice:delete')) {
        buttons.push(h(NButton, { size: 'small', type: 'error', onClick: () => handleDelete(row) }, { default: () => '删除' }))
      }
      return h(NSpace, { class: 'table-actions' }, { default: () => buttons })
    }
  }
]

const modalVisible = ref(false)
const modalTitle = ref('新增通知')
const formRef = ref<FormInst | null>(null)
const submitLoading = ref(false)
const formData = reactive<SysNotice & { channels?: string[]; targetIds?: string[] }>({
  id: undefined,
  title: '',
  content: '',
  noticeType: 1,
  channels: ['station'],
  targetType: 3,
  targetIds: [],
  status: 0
})
const rules: FormRules = {
  title: [{ required: true, message: '请输入通知标题', trigger: 'blur' }],
  noticeType: [{ required: true, type: 'number', message: '请选择通知类型', trigger: 'change' }],
  content: [{ required: true, message: '请输入通知内容', trigger: 'blur' }]
}

const detailVisible = ref(false)
const detailData = ref<SysNotice | null>(null)

const sendLogsVisible = ref(false)
const sendLogsNoticeId = ref('')
const sendLogsNoticeTitle = ref('')
const sendLogsData = ref<NoticeSendLog[]>([])
const sendLogsLoading = ref(false)
const sendLogsResending = ref(false)
const retryingChannel = ref<string | null>(null)

const CHANNEL_NAMES: Record<string, string> = {
  station: '站内信',
  email: '邮件',
  dingtalk: '钉钉',
  feishu: '飞书',
  wechat_work: '企业微信'
}

const sendLogColumns: DataTableColumns<NoticeSendLog> = [
  { title: '推送渠道', key: 'channel', width: 100, render: row => CHANNEL_NAMES[row.channel] || row.channel },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: row => h(NTag, { type: row.status === 1 ? 'success' : 'error', size: 'small' }, { default: () => (row.status === 1 ? '成功' : '失败') })
  },
  { title: '目标/成功', key: 'count', width: 100, render: row => `${row.targetCount ?? 0} / ${row.successCount ?? 0}` },
  { title: '失败原因', key: 'errorMsg', ellipsis: { tooltip: true } },
  { title: '推送时间', key: 'sendTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 80,
    render: row => row.status === 2 && permission.can('message:notice:edit')
      ? h(NButton, {
        size: 'small',
        type: 'primary',
        loading: retryingChannel.value === row.channel,
        onClick: () => handleRetry(row.channel)
      }, { default: () => '重试' })
      : null
  }
]

function onWebhookToggle(checked: boolean) {
  webhookExpanded.value = checked
  if (!checked && formData.channels) {
    formData.channels = formData.channels.filter(code => !['dingtalk', 'feishu', 'wechat_work'].includes(code))
  }
}

async function loadData() {
  loading.value = true
  try {
    const res = await noticeApi.page({
      page: pagination.page,
      pageSize: pagination.pageSize,
      title: searchForm.title || undefined,
      noticeType: searchForm.noticeType,
      status: searchForm.status
    })
    tableData.value = res.records
    pagination.itemCount = res.total
  } finally {
    loading.value = false
  }
}

async function loadChannels() {
  try {
    channelOptions.value = await noticeApi.channels()
  } catch (error) {
    channelOptions.value = []
    message.warning(error instanceof Error ? error.message : '推送渠道配置加载失败，已使用默认选项')
  }
}

async function loadUsers() {
  const users = await systemApi.users()
  userOptions.value = users.map(user => ({ label: `${user.displayName} (${user.username})`, value: user.id }))
}

function handleSearch() {
  pagination.page = 1
  loadData()
}

function handleReset() {
  searchForm.title = ''
  searchForm.noticeType = null
  searchForm.status = null
  handleSearch()
}

async function handleAdd() {
  modalTitle.value = '新增通知'
  Object.assign(formData, {
    id: undefined,
    title: '',
    content: '',
    noticeType: 1,
    channels: ['station'],
    targetType: 3,
    targetIds: [],
    status: 0
  })
  webhookExpanded.value = false
  await Promise.all([loadChannels(), loadUsers()])
  modalVisible.value = true
}

async function handleEdit(row: SysNotice) {
  modalTitle.value = '编辑通知'
  await Promise.all([loadChannels(), loadUsers()])
  const detail = await noticeApi.detail(row.id!)
  Object.assign(formData, detail)
  if (!formData.channels?.length) formData.channels = ['station']
  if (formData.targetType == null) formData.targetType = 3
  if (!formData.targetIds) formData.targetIds = []
  webhookExpanded.value = formData.channels.some(code => ['dingtalk', 'feishu', 'wechat_work'].includes(code))
  modalVisible.value = true
}

function handleView(row: SysNotice) {
  detailData.value = row
  detailVisible.value = true
}

async function handleShowSendLogs(row: SysNotice) {
  sendLogsNoticeId.value = row.id!
  sendLogsNoticeTitle.value = row.title
  sendLogsVisible.value = true
  sendLogsLoading.value = true
  try {
    sendLogsData.value = await noticeApi.sendLogs(row.id!)
  } finally {
    sendLogsLoading.value = false
  }
}

async function handleRetry(channel: string) {
  retryingChannel.value = channel
  try {
    await noticeApi.retry(sendLogsNoticeId.value, channel)
    message.success('重试成功')
    sendLogsData.value = await noticeApi.sendLogs(sendLogsNoticeId.value)
  } finally {
    retryingChannel.value = null
  }
}

async function handleResendInModal() {
  dialog.warning({
    title: '再次推送',
    content: `确定要再次推送「${sendLogsNoticeTitle.value}」吗？将按当前配置重新发送，并追加到下方记录。`,
    positiveText: '确定推送',
    negativeText: '取消',
    onPositiveClick: async () => {
      sendLogsResending.value = true
      try {
        await noticeApi.resend(sendLogsNoticeId.value)
        message.success('已再次推送')
        sendLogsData.value = await noticeApi.sendLogs(sendLogsNoticeId.value)
        await loadData()
      } finally {
        sendLogsResending.value = false
      }
    }
  })
}

function handlePublish(row: SysNotice) {
  dialog.warning({
    title: '提示',
    content: '确定要发布该通知吗？将按配置的渠道和推送对象发送。',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await noticeApi.publish(row.id!)
      message.success('发布成功')
      await loadData()
    }
  })
}

function handleResend(row: SysNotice) {
  dialog.warning({
    title: '再次推送',
    content: `确定要再次推送「${row.title}」吗？将按当前配置的渠道和推送对象重新发送，并追加到通知记录。`,
    positiveText: '确定推送',
    negativeText: '取消',
    onPositiveClick: async () => {
      await noticeApi.resend(row.id!)
      message.success('已再次推送')
      await loadData()
    }
  })
}

async function handleSubmit() {
  await formRef.value?.validate()
  submitLoading.value = true
  try {
    const payload = {
      ...formData,
      channels: formData.channels?.length ? formData.channels : ['station'],
      targetIds: formData.targetType === 3 ? [] : (formData.targetIds || [])
    }
    if (formData.id) {
      await noticeApi.update(formData.id, payload)
      message.success('更新成功')
    } else {
      await noticeApi.create(payload)
      message.success('创建成功')
    }
    modalVisible.value = false
    await loadData()
  } finally {
    submitLoading.value = false
  }
}

function handleDelete(row: SysNotice) {
  dialog.warning({
    title: '提示',
    content: `确定要删除通知"${row.title}"吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await noticeApi.remove(row.id!)
      message.success('删除成功')
      await loadData()
    }
  })
}

onMounted(() => {
  loadData()
  loadChannels()
})
</script>

<template>
  <div class="page-container">
    <NCard class="page-layout monitor-page-card">
      <div class="search-form">
        <NForm inline :model="searchForm" label-placement="left">
          <NFormItem label="标题">
            <NInput v-model:value="searchForm.title" placeholder="请输入标题" clearable />
          </NFormItem>
          <NFormItem label="类型">
            <NSelect v-model:value="searchForm.noticeType" placeholder="请选择类型" :options="noticeTypeOptions" clearable style="width: 120px" />
          </NFormItem>
          <NFormItem label="状态">
            <NSelect v-model:value="searchForm.status" placeholder="请选择状态" :options="statusOptions" clearable style="width: 120px" />
          </NFormItem>
          <NFormItem>
            <NSpace>
              <NButton type="primary" @click="handleSearch">
                <template #icon><NIcon><SearchOutline /></NIcon></template>
                搜索
              </NButton>
              <NButton @click="handleReset">
                <template #icon><NIcon><RefreshOutline /></NIcon></template>
                重置
              </NButton>
            </NSpace>
          </NFormItem>
        </NForm>
      </div>

      <div class="table-toolbar">
        <NButton v-if="permission.can('message:notice:add')" type="primary" @click="handleAdd">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新增通知
        </NButton>
      </div>

      <NDataTable :columns="columns" :data="tableData" :loading="loading" :row-key="(row: SysNotice) => row.id!" :scroll-x="1100" remote />

      <div class="pagination-bar">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50, 100]"
          show-size-picker
          show-quick-jumper
          @update:page="loadData"
          @update:page-size="() => { pagination.page = 1; loadData() }"
        >
          <template #prefix>共 {{ pagination.itemCount }} 条</template>
        </NPagination>
      </div>
    </NCard>

    <NModal v-model:show="modalVisible" :title="modalTitle" preset="card" style="width: 700px" :mask-closable="false">
      <NForm ref="formRef" :model="formData" :rules="rules" label-placement="left" label-width="80">
        <NFormItem label="通知标题" path="title">
          <NInput v-model:value="formData.title" placeholder="请输入通知标题" />
        </NFormItem>
        <NFormItem label="通知类型" path="noticeType">
          <NSelect v-model:value="formData.noticeType" placeholder="请选择通知类型" :options="noticeTypeOptions" />
        </NFormItem>
        <NFormItem label="推送渠道">
          <div class="channel-options">
            <NSpace vertical>
              <NSpace>
                <NCheckboxGroup v-model:value="formData.channels">
                  <NSpace>
                    <NCheckbox
                      v-for="ch in baseChannelOptions"
                      :key="ch.code"
                      :value="ch.code"
                      :disabled="ch.code !== 'station' && !ch.enabled"
                    >
                      {{ ch.name }}{{ ch.code !== 'station' && !ch.enabled ? '(未配置)' : '' }}
                    </NCheckbox>
                  </NSpace>
                </NCheckboxGroup>
                <NCheckbox :checked="webhookExpanded" @update:checked="onWebhookToggle">
                  Webhook(飞书/钉钉/企业微信)
                </NCheckbox>
              </NSpace>
              <div v-if="webhookExpanded" class="webhook-sub-options">
                <NCheckboxGroup v-model:value="formData.channels">
                  <NSpace>
                    <NCheckbox
                      v-for="ch in webhookChannelOptions"
                      :key="ch.code"
                      :value="ch.code"
                      :disabled="!ch.enabled"
                    >
                      {{ ch.name }}{{ !ch.enabled ? '(未配置)' : '' }}
                    </NCheckbox>
                  </NSpace>
                </NCheckboxGroup>
                <p class="field-hint">可在「系统配置」中启用邮件与 Webhook 推送。</p>
              </div>
            </NSpace>
          </div>
        </NFormItem>
        <NFormItem label="推送对象">
          <NRadioGroup v-model:value="formData.targetType">
            <NSpace>
              <NRadio :value="1">指定用户</NRadio>
              <NRadio :value="3">全部推送</NRadio>
            </NSpace>
          </NRadioGroup>
        </NFormItem>
        <NFormItem v-if="formData.targetType === 1" label="选择用户">
          <NSelect v-model:value="formData.targetIds" multiple filterable placeholder="请选择用户" :options="userOptions" style="width: 100%" />
        </NFormItem>
        <NFormItem label="通知内容" path="content">
          <NInput v-model:value="formData.content" type="textarea" placeholder="请输入通知内容" :rows="6" />
        </NFormItem>
        <NFormItem label="状态">
          <NRadioGroup v-model:value="formData.status">
            <NRadio :value="0">草稿</NRadio>
            <NRadio :value="1">发布</NRadio>
          </NRadioGroup>
        </NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="modalVisible = false">取消</NButton>
          <NButton type="primary" :loading="submitLoading" @click="handleSubmit">确定</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="detailVisible" preset="card" title="通知详情" style="width: 600px">
      <div v-if="detailData" class="notice-detail">
        <h3>{{ detailData.title }}</h3>
        <div class="notice-meta">
          <span>发布者：{{ detailData.createName }}</span>
          <span>发布时间：{{ detailData.createTime }}</span>
        </div>
        <NDivider />
        <div class="notice-content">{{ detailData.content }}</div>
      </div>
    </NModal>

    <NModal v-model:show="sendLogsVisible" preset="card" :title="`通知记录：${sendLogsNoticeTitle}`" style="width: 680px">
      <div class="send-logs-toolbar">
        <span class="send-logs-hint">每次推送会追加记录，失败渠道可单独重试</span>
        <NButton
          v-if="permission.can('message:notice:edit')"
          type="primary"
          size="small"
          :loading="sendLogsResending"
          @click="handleResendInModal"
        >
          再次推送
        </NButton>
      </div>
      <NDataTable :columns="sendLogColumns" :data="sendLogsData" :loading="sendLogsLoading" size="small" />
    </NModal>
  </div>
</template>

<style scoped>
.notice-detail h3 {
  margin: 0 0 12px;
  font-size: 18px;
}

.notice-meta {
  display: flex;
  gap: 24px;
  font-size: 13px;
  color: #9ca3af;
}

.send-logs-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.send-logs-hint {
  font-size: 13px;
  color: #9ca3af;
}

.notice-content {
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.webhook-sub-options {
  padding-left: 24px;
  margin-top: 8px;
}
</style>
