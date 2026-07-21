<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import {
  NButton,
  NCard,
  NEmpty,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NModal,
  NPopconfirm,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  useMessage,
  type FormInst,
  type FormRules
} from 'naive-ui'
import {
  AddOutline,
  CloseOutline,
  ContractOutline,
  CreateOutline,
  ExpandOutline,
  FlashOutline,
  SearchOutline,
  ServerOutline,
  TerminalOutline,
  TrashOutline
} from '@vicons/ionicons5'
import { Terminal } from '@xterm/xterm'
import { FitAddon } from '@xterm/addon-fit'
import '@xterm/xterm/css/xterm.css'
import PageShell from '@/components/PageShell.vue'
import { monitorApi, type ManagedServer, type ManagedServerSave } from '@/api/monitor'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()

const servers = ref<ManagedServer[]>([])
const loading = ref(false)
const searchName = ref('')
const searchStatus = ref<number | null>(null)
const testingId = ref<string | null>(null)

const statusOptions = [
  { label: '启用', value: 1 },
  { label: '禁用', value: 0 }
]

const showModal = ref(false)
const formRef = ref<FormInst | null>(null)
const editingId = ref<string | null>(null)
const submitting = ref(false)
const testingForm = ref(false)

const formData = ref<ManagedServerSave>({
  name: '',
  host: '',
  port: 22,
  username: 'root',
  authType: 1,
  password: '',
  privateKey: '',
  passphrase: '',
  description: '',
  status: 1,
  sort: 0
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入服务器名称', trigger: 'blur' }],
  host: [{ required: true, message: '请输入服务器地址', trigger: 'blur' }],
  port: [{ required: true, type: 'number', message: '请输入端口', trigger: 'blur' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  authType: [{ required: true, type: 'number', message: '请选择认证方式', trigger: 'change' }]
}

const showTerminal = ref(false)
const terminalRef = ref<HTMLElement | null>(null)
const connectingServer = ref<ManagedServer | null>(null)
const isFullscreen = ref(false)
let terminal: Terminal | null = null
let fitAddon: FitAddon | null = null
let ws: WebSocket | null = null

async function loadServers() {
  loading.value = true
  try {
    const res = await monitorApi.serverManagerPage({
      page: 1,
      pageSize: 100,
      name: searchName.value || undefined,
      status: searchStatus.value
    })
    servers.value = res.records || []
  } catch (error) {
    message.error(error instanceof Error ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function handleAdd() {
  editingId.value = null
  formData.value = {
    name: '',
    host: '',
    port: 22,
    username: 'root',
    authType: 1,
    password: '',
    privateKey: '',
    passphrase: '',
    description: '',
    status: 1,
    sort: 0
  }
  showModal.value = true
}

function handleEdit(server: ManagedServer) {
  editingId.value = server.id
  formData.value = {
    name: server.name,
    host: server.host,
    port: server.port,
    username: server.username,
    authType: server.authType,
    password: '',
    privateKey: '',
    passphrase: '',
    description: server.description || '',
    status: server.status,
    sort: server.sort
  }
  showModal.value = true
}

async function handleDelete(id: string) {
  try {
    await monitorApi.deleteManagedServer(id)
    message.success('删除成功')
    await loadServers()
  } catch (error) {
    message.error(error instanceof Error ? error.message : '删除失败')
  }
}

async function handleTest(server: ManagedServer) {
  testingId.value = server.id
  try {
    const success = await monitorApi.testManagedServer(server.id)
    if (success) {
      message.success('连接成功')
      await loadServers()
    } else {
      message.error('连接失败')
    }
  } catch (error) {
    message.error(error instanceof Error ? error.message : '连接测试失败')
  } finally {
    testingId.value = null
  }
}

async function handleTestForm() {
  testingForm.value = true
  try {
    const success = await monitorApi.testManagedServerParams({
      host: formData.value.host,
      port: formData.value.port,
      username: formData.value.username,
      authType: formData.value.authType,
      password: formData.value.password,
      privateKey: formData.value.privateKey,
      passphrase: formData.value.passphrase
    })
    message[success ? 'success' : 'error'](success ? '连接成功' : '连接失败，请检查配置')
  } catch (error) {
    message.error(error instanceof Error ? error.message : '连接测试失败')
  } finally {
    testingForm.value = false
  }
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
    submitting.value = true
    if (editingId.value) {
      await monitorApi.updateManagedServer(editingId.value, formData.value)
      message.success('修改成功')
    } else {
      await monitorApi.createManagedServer(formData.value)
      message.success('添加成功')
    }
    showModal.value = false
    await loadServers()
  } catch (error) {
    if (error instanceof Error && error.message) message.error(error.message)
  } finally {
    submitting.value = false
  }
}

async function handleConnect(server: ManagedServer) {
  connectingServer.value = server
  showTerminal.value = true
  await nextTick()
  initTerminal(server)
}

function initTerminal(server: ManagedServer) {
  if (!terminalRef.value) return
  disposeTerminal()

  terminal = new Terminal({
    cursorBlink: true,
    fontSize: 14,
    fontFamily: 'Menlo, Monaco, "Courier New", monospace',
    theme: {
      background: '#1e1e1e',
      foreground: '#d4d4d4',
      cursor: '#ffffff'
    }
  })
  fitAddon = new FitAddon()
  terminal.loadAddon(fitAddon)
  terminal.open(terminalRef.value)
  fitAddon.fit()

  const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  const { getAuthToken, getAuthTokenName } = await import('@/utils/auth-token')
  const token = getAuthToken()
  const tokenQuery = token ? `?${encodeURIComponent(getAuthTokenName())}=${encodeURIComponent(token)}` : ''
  ws = new WebSocket(`${protocol}//${location.host}/ws/ssh${tokenQuery}`)

  ws.onopen = () => {
    ws?.send(JSON.stringify({
      type: 'connect',
      serverId: server.id,
      cols: terminal?.cols || 80,
      rows: terminal?.rows || 24
    }))
  }

  ws.onmessage = event => {
    try {
      const msg = JSON.parse(event.data)
      if (msg.type === 'data') terminal?.write(msg.data)
      else if (msg.type === 'connected') terminal?.write('\r\n\x1b[32m连接成功！\x1b[0m\r\n\r\n')
      else if (msg.type === 'error') terminal?.write(`\r\n\x1b[31m错误: ${msg.message}\x1b[0m\r\n`)
    } catch {
      // ignore
    }
  }

  ws.onerror = () => {
    terminal?.write('\r\n\x1b[31mWebSocket 连接失败\x1b[0m\r\n')
  }

  ws.onclose = () => {
    terminal?.write('\r\n\x1b[33m连接已断开\x1b[0m\r\n')
  }

  terminal.onData(data => {
    if (ws?.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ type: 'data', data }))
    }
  })
}

function disposeTerminal() {
  try {
    ws?.close()
  } catch {
    // ignore
  }
  ws = null
  terminal?.dispose()
  terminal = null
  fitAddon = null
}

function disconnectTerminal() {
  disposeTerminal()
  showTerminal.value = false
  isFullscreen.value = false
  connectingServer.value = null
}

function toggleFullscreen() {
  isFullscreen.value = !isFullscreen.value
  nextTick(() => {
    setTimeout(() => {
      if (fitAddon && terminal) {
        fitAddon.fit()
        ws?.send(JSON.stringify({ type: 'resize', cols: terminal.cols, rows: terminal.rows }))
      }
    }, 100)
  })
}

onMounted(loadServers)
onUnmounted(disposeTerminal)
</script>

<template>
  <PageShell title="服务器管理" subtitle="管理 SSH 远程主机，支持连接测试与 Web 终端。">
    <NCard size="small" bordered class="page-card toolbar-card">
      <div class="toolbar">
        <NSpace>
          <NInput v-model:value="searchName" clearable placeholder="搜索服务器名称" style="width: 200px">
            <template #prefix><NIcon><SearchOutline /></NIcon></template>
          </NInput>
          <NSelect v-model:value="searchStatus" clearable placeholder="状态" :options="statusOptions" style="width: 120px" />
          <NButton type="primary" @click="loadServers">
            <template #icon><NIcon><SearchOutline /></NIcon></template>
            搜索
          </NButton>
        </NSpace>
        <NButton v-if="permission.can('monitor:server-manager:add')" type="primary" @click="handleAdd">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新增服务器
        </NButton>
      </div>
    </NCard>

    <div class="server-grid">
      <NCard v-for="server in servers" :key="server.id" class="server-card" hoverable bordered>
        <div class="server-header">
          <div class="server-icon" :class="{ online: server.status === 1 }">
            <NIcon size="28"><ServerOutline /></NIcon>
          </div>
          <div class="server-info">
            <div class="server-name">{{ server.name }}</div>
            <div class="server-host">{{ server.host }}:{{ server.port }}</div>
          </div>
          <NTag :type="server.status === 1 ? 'success' : 'default'" size="small">
            {{ server.status === 1 ? '启用' : '禁用' }}
          </NTag>
        </div>

        <div class="server-details">
          <div class="detail-item">
            <span class="label">用户名:</span>
            <span class="value">{{ server.username }}</span>
          </div>
          <div class="detail-item">
            <span class="label">认证方式:</span>
            <span class="value">{{ server.authType === 1 ? '密码' : '密钥' }}</span>
          </div>
          <div v-if="server.lastConnectTime" class="detail-item">
            <span class="label">最后连接:</span>
            <span class="value">{{ server.lastConnectTime }}</span>
          </div>
          <div v-if="server.description" class="detail-item">
            <span class="label">描述:</span>
            <span class="value">{{ server.description }}</span>
          </div>
        </div>

        <div class="server-actions">
          <NButton
            v-if="permission.can('monitor:server-manager:connect')"
            type="primary"
            size="small"
            :disabled="server.status !== 1"
            @click="handleConnect(server)"
          >
            <template #icon><NIcon><TerminalOutline /></NIcon></template>
            连接
          </NButton>
          <NButton
            v-if="permission.can('monitor:server-manager:test')"
            size="small"
            :loading="testingId === server.id"
            @click="handleTest(server)"
          >
            <template #icon><NIcon><FlashOutline /></NIcon></template>
            测试
          </NButton>
          <NButton
            v-if="permission.can('monitor:server-manager:edit')"
            size="small"
            @click="handleEdit(server)"
          >
            <template #icon><NIcon><CreateOutline /></NIcon></template>
            编辑
          </NButton>
          <NPopconfirm v-if="permission.can('monitor:server-manager:delete')" @positive-click="handleDelete(server.id)">
            <template #trigger>
              <NButton size="small" type="error">
                <template #icon><NIcon><TrashOutline /></NIcon></template>
                删除
              </NButton>
            </template>
            确定删除该服务器吗？
          </NPopconfirm>
        </div>
      </NCard>

      <div v-if="!loading && servers.length === 0" class="empty-state">
        <NEmpty description="暂无服务器">
          <template #extra>
            <NButton v-if="permission.can('monitor:server-manager:add')" type="primary" @click="handleAdd">添加服务器</NButton>
          </template>
        </NEmpty>
      </div>
    </div>

    <NModal
      v-model:show="showModal"
      preset="card"
      :title="editingId ? '编辑服务器' : '新增服务器'"
      style="width: 600px"
      :mask-closable="false"
    >
      <NForm ref="formRef" :model="formData" :rules="rules" label-placement="left" label-width="100">
        <NFormItem label="服务器名称" path="name">
          <NInput v-model:value="formData.name" placeholder="请输入服务器名称" />
        </NFormItem>
        <NFormItem label="服务器地址" path="host">
          <NInput v-model:value="formData.host" placeholder="请输入IP地址或域名" />
        </NFormItem>
        <NFormItem label="SSH端口" path="port">
          <NInputNumber v-model:value="formData.port" :min="1" :max="65535" style="width: 100%" />
        </NFormItem>
        <NFormItem label="用户名" path="username">
          <NInput v-model:value="formData.username" placeholder="请输入SSH用户名" />
        </NFormItem>
        <NFormItem label="认证方式" path="authType">
          <NRadioGroup v-model:value="formData.authType">
            <NRadio :value="1">密码</NRadio>
            <NRadio :value="2">密钥</NRadio>
          </NRadioGroup>
        </NFormItem>
        <NFormItem v-if="formData.authType === 1" label="密码" path="password">
          <NInput
            v-model:value="formData.password"
            type="password"
            show-password-on="click"
            :placeholder="editingId ? '不修改请留空' : '请输入密码'"
          />
        </NFormItem>
        <NFormItem v-if="formData.authType === 2" label="私钥" path="privateKey">
          <NInput v-model:value="formData.privateKey" type="textarea" :rows="4" placeholder="请粘贴私钥内容" />
        </NFormItem>
        <NFormItem v-if="formData.authType === 2" label="私钥密码">
          <NInput v-model:value="formData.passphrase" type="password" show-password-on="click" placeholder="如有请输入" />
        </NFormItem>
        <NFormItem label="描述">
          <NInput v-model:value="formData.description" type="textarea" :rows="2" placeholder="请输入描述" />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="formData.sort" :min="0" style="width: 100%" />
        </NFormItem>
        <NFormItem label="状态">
          <NSwitch v-model:value="formData.status" :checked-value="1" :unchecked-value="0" />
        </NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton
            v-if="permission.can('monitor:server-manager:test')"
            :loading="testingForm"
            @click="handleTestForm"
          >
            测试连接
          </NButton>
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" :loading="submitting" @click="handleSubmit">确定</NButton>
        </NSpace>
      </template>
    </NModal>

    <div v-if="showTerminal" class="terminal-modal" :class="{ fullscreen: isFullscreen }">
      <div class="terminal-modal-mask" @click="!isFullscreen && disconnectTerminal()" />
      <div class="terminal-modal-content">
        <div class="terminal-modal-header">
          <span class="terminal-title">SSH终端 - {{ connectingServer?.name }}</span>
          <div class="terminal-header-actions">
            <NButton quaternary circle size="small" :title="isFullscreen ? '退出全屏' : '全屏'" @click="toggleFullscreen">
              <template #icon>
                <NIcon size="18"><ContractOutline v-if="isFullscreen" /><ExpandOutline v-else /></NIcon>
              </template>
            </NButton>
            <NButton quaternary circle size="small" title="关闭" @click="disconnectTerminal">
              <template #icon><NIcon size="18"><CloseOutline /></NIcon></template>
            </NButton>
          </div>
        </div>
        <div class="terminal-modal-body">
          <div ref="terminalRef" class="terminal-container" />
        </div>
        <div class="terminal-modal-footer">
          <NButton @click="disconnectTerminal">断开连接</NButton>
        </div>
      </div>
    </div>
  </PageShell>
</template>

<style scoped>
.toolbar-card { margin-bottom: 16px; }
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.server-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}
.server-card { border-radius: 12px; }
.server-header {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}
.server-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f3f4f6;
  color: #6b7280;
  flex-shrink: 0;
}
.server-icon.online {
  background: #d1fae5;
  color: #059669;
}
.server-info { flex: 1; min-width: 0; }
.server-name { font-size: 16px; font-weight: 600; color: #111827; }
.server-host { margin-top: 4px; font-size: 13px; color: #6b7280; }
.server-details {
  background: #f9fafb;
  border-radius: 8px;
  padding: 12px;
  display: grid;
  gap: 8px;
  margin-bottom: 14px;
}
.detail-item {
  display: flex;
  gap: 8px;
  font-size: 13px;
}
.detail-item .label { color: #6b7280; flex-shrink: 0; }
.detail-item .value { color: #111827; word-break: break-all; }
.server-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.empty-state {
  grid-column: 1 / -1;
  padding: 48px 0;
}
.terminal-modal {
  position: fixed;
  inset: 0;
  z-index: 3000;
  display: flex;
  align-items: center;
  justify-content: center;
}
.terminal-modal-mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
}
.terminal-modal-content {
  position: relative;
  width: min(960px, calc(100vw - 48px));
  height: min(640px, calc(100vh - 48px));
  background: #fff;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
}
.terminal-modal.fullscreen .terminal-modal-content {
  width: 100vw;
  height: 100vh;
  border-radius: 0;
}
.terminal-modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid #e5e7eb;
}
.terminal-title { font-weight: 600; color: #111827; }
.terminal-header-actions { display: flex; gap: 4px; }
.terminal-modal-body {
  flex: 1;
  min-height: 0;
  background: #1e1e1e;
  padding: 8px;
}
.terminal-container { width: 100%; height: 100%; }
.terminal-modal-footer {
  display: flex;
  justify-content: flex-end;
  padding: 12px 16px;
  border-top: 1px solid #e5e7eb;
}
body.dark-theme .server-name { color: rgba(255, 255, 255, 0.9); }
body.dark-theme .server-host,
body.dark-theme .detail-item .label { color: rgba(255, 255, 255, 0.55); }
body.dark-theme .detail-item .value { color: rgba(255, 255, 255, 0.85); }
body.dark-theme .server-details { background: rgba(255, 255, 255, 0.06); }
body.dark-theme .server-icon { background: rgba(255, 255, 255, 0.08); }
</style>
