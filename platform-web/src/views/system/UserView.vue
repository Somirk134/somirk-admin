<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDropdown,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NIcon,
  NInput,
  NModal,
  NPagination,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  NAlert,
  NTooltip,
  useDialog,
  useMessage,
  type DataTableColumns,
  type DropdownOption,
  type FormInst,
  type FormRules
} from 'naive-ui'
import {
  AddOutline,
  CheckmarkCircleOutline,
  ChevronDownOutline,
  CloseCircleOutline,
  CloudUploadOutline,
  DownloadOutline,
  RefreshOutline,
  SearchOutline
} from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type SystemRole, type SystemUser, type UserStatus } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'
import { shortId } from '@/utils/id'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()
const formRef = ref<FormInst | null>(null)

const allUsers = ref<SystemUser[]>([])
const roles = ref<SystemRole[]>([])
const loading = ref(false)
const checkedRowKeys = ref<string[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)

const searchForm = reactive({
  username: '',
  userType: null as string | null,
  status: null as UserStatus | null
})
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const statusOptions = [
  { label: '启用', value: 'ACTIVE' as UserStatus },
  { label: '禁用', value: 'DISABLED' as UserStatus },
  { label: '待审核', value: 'PENDING' as UserStatus },
  { label: '审核拒绝', value: 'REJECTED' as UserStatus }
]

const statusMeta: Record<UserStatus, { type: 'success' | 'error' | 'warning' | 'default'; label: string }> = {
  ACTIVE: { type: 'success', label: '启用' },
  DISABLED: { type: 'error', label: '禁用' },
  PENDING: { type: 'warning', label: '待审核' },
  REJECTED: { type: 'error', label: '审核拒绝' }
}

const form = ref({
  username: '',
  password: '',
  displayName: '',
  email: '',
  phone: '',
  gender: 0,
  status: 'ACTIVE' as UserStatus,
  roleIds: [] as string[]
})

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  displayName: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  roleIds: [{ type: 'array', required: true, message: '请选择角色', trigger: 'change' }]
}

const editingRow = computed(() => allUsers.value.find(user => user.id === editingId.value) ?? null)
const statusSwitchDisabled = computed(() =>
  editingRow.value?.status === 'PENDING' || editingRow.value?.status === 'REJECTED'
)
const roleOptions = computed(() => roles.value.map(item => ({ label: item.name, value: item.id })))
const userTypeOptions = computed(() => roles.value.map(item => ({ label: item.name, value: item.id })))

function roleNames(roleIds: string[]) {
  return roleIds
    .map(id => roles.value.find(role => role.id === id)?.name)
    .filter((name): name is string => Boolean(name))
}

function shortUserId(id: string) {
  return shortId(id)
}

const filteredUsers = computed(() => {
  let rows = [...allUsers.value]
  if (searchForm.username) {
    rows = rows.filter(item =>
      item.username.includes(searchForm.username) || item.displayName.includes(searchForm.username)
    )
  }
  if (searchForm.userType) {
    rows = rows.filter(item => item.roleIds.includes(searchForm.userType!))
  }
  if (searchForm.status) rows = rows.filter(item => item.status === searchForm.status)
  pagination.itemCount = rows.length
  const start = (pagination.page - 1) * pagination.pageSize
  return rows.slice(start, start + pagination.pageSize)
})

const pendingCount = computed(() => allUsers.value.filter(user => user.status === 'PENDING').length)

function renderUserTypeTags(roleIds: string[]) {
  const names = roleNames(roleIds)
  if (!names.length) return '-'
  return h(
    NSpace,
    { size: 4, wrap: true },
    {
      default: () => names.map(name => h('span', { class: 'user-type-tag' }, name))
    }
  )
}

function renderStatusTag(status: UserStatus) {
  const meta = statusMeta[status] ?? { type: 'default' as const, label: status }
  return h(NTag, { size: 'small', type: meta.type }, { default: () => meta.label })
}

function renderActions(row: SystemUser) {
  const buttons: ReturnType<typeof h>[] = []

  if (row.status === 'PENDING' && permission.can('system:user:edit')) {
    buttons.push(
      h(
        NButton,
        { size: 'small', type: 'success', onClick: () => handleApprove(row) },
        {
          default: () => '通过',
          icon: () => h(NIcon, null, { default: () => h(CheckmarkCircleOutline) })
        }
      ),
      h(
        NButton,
        { size: 'small', type: 'error', onClick: () => handleReject(row) },
        {
          default: () => '拒绝',
          icon: () => h(NIcon, null, { default: () => h(CloseCircleOutline) })
        }
      )
    )
  }

  if (permission.can('system:user:edit')) {
    buttons.push(
      h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' })
    )
  }

  if (permission.can('system:user:delete') && row.username !== 'admin') {
    buttons.push(
      h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' })
    )
  }

  if (permission.can('system:user:edit')) {
    const moreOptions: DropdownOption[] = []
    if (row.status !== 'PENDING') {
      moreOptions.push({ label: '重置密码', key: 'resetPassword' })
    }
    moreOptions.push({ label: row.isQuit ? '取消离职' : '离职', key: 'toggleQuit' })

    buttons.push(
      h(
        NDropdown,
        {
          trigger: 'click',
          options: moreOptions,
          onSelect: key => {
            if (key === 'resetPassword') handleResetPassword(row)
            if (key === 'toggleQuit') handleToggleQuit(row)
          }
        },
        {
          default: () =>
            h(NButton, { size: 'small' }, {
              default: () => '更多',
              icon: () => h(NIcon, null, { default: () => h(ChevronDownOutline) })
            })
        }
      )
    )
  }

  return buttons.length
    ? h(NSpace, { class: 'table-actions user-actions', size: 6, wrap: false }, { default: () => buttons })
    : '-'
}

const columns: DataTableColumns<SystemUser> = [
  { type: 'selection' },
  {
    title: 'ID',
    key: 'id',
    width: 88,
    render: row =>
      h(NTooltip, null, {
        trigger: () => h('span', { class: 'mono-id' }, shortUserId(row.id)),
        default: () => row.id
      })
  },
  { title: '用户名', key: 'username', width: 110 },
  { title: '昵称', key: 'displayName', width: 110 },
  { title: '部门', key: 'deptName', width: 100, render: row => row.deptName || '-' },
  { title: '岗位', key: 'post', width: 100, render: () => '-' },
  {
    title: '用户类型',
    key: 'roleIds',
    width: 130,
    render: row => renderUserTypeTags(row.roleIds)
  },
  { title: '手机号', key: 'phone', width: 130, render: row => row.phone || '-' },
  {
    title: '离职',
    key: 'isQuit',
    width: 72,
    render: row =>
      h(
        NTag,
        { size: 'small', type: row.isQuit ? 'warning' : 'success' },
        { default: () => (row.isQuit ? '是' : '否') }
      )
  },
  {
    title: '状态',
    key: 'status',
    width: 96,
    render: row => renderStatusTag(row.status)
  },
  { title: '创建时间', key: 'createdAt', width: 170, render: row => row.createdAt || '-' },
  {
    title: '操作',
    key: 'actions',
    minWidth: 300,
    fixed: 'right',
    className: 'col-actions',
    render: row => renderActions(row)
  }
]

async function load() {
  loading.value = true
  try {
    const [userRows, roleRows] = await Promise.all([systemApi.users(), systemApi.roles()])
    allUsers.value = userRows
    roles.value = roleRows
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
}

function handleReset() {
  searchForm.username = ''
  searchForm.userType = null
  searchForm.status = null
  handleSearch()
}

function resetForm() {
  form.value = {
    username: '',
    password: '',
    displayName: '',
    email: '',
    phone: '',
    gender: 0,
    status: 'ACTIVE',
    roleIds: []
  }
  editingId.value = null
}

function openCreate() {
  resetForm()
  showModal.value = true
}

function openEdit(row: SystemUser) {
  editingId.value = row.id
  form.value = {
    username: row.username,
    password: '',
    displayName: row.displayName,
    email: row.email,
    phone: row.phone ?? '',
    gender: row.gender ?? 0,
    status: row.status === 'ACTIVE' || row.status === 'DISABLED' ? row.status : 'DISABLED',
    roleIds: [...row.roleIds]
  }
  showModal.value = true
}

async function save() {
  try {
    await formRef.value?.validate()
    const payload = {
      ...form.value,
      deptId: null,
      deptName: ''
    }
    if (editingId.value) {
      await systemApi.updateUser(editingId.value, payload)
      message.success('用户已更新')
    } else {
      await systemApi.createUser(payload)
      message.success('用户已创建')
    }
    showModal.value = false
    await load()
  } catch (error) {
    if (error instanceof Error && error.message) message.error(error.message)
  }
}

function handleApprove(row: SystemUser) {
  dialog.success({
    title: '审核通过',
    content: `确定通过用户「${row.username}」的注册申请吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.approveUser(row.id)
      message.success('审核通过')
      await load()
    }
  })
}

function handleReject(row: SystemUser) {
  dialog.warning({
    title: '审核拒绝',
    content: `确定拒绝用户「${row.username}」的注册申请吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.rejectUser(row.id)
      message.success('已拒绝')
      await load()
    }
  })
}

function handleResetPassword(row: SystemUser) {
  dialog.warning({
    title: '重置密码',
    content: `确定重置用户「${row.username}」的密码吗？重置后密码为 Somirk@2026`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.resetUserPassword(row.id)
      message.success('密码已重置')
    }
  })
}

function handleToggleQuit(row: SystemUser) {
  const nextQuit = !row.isQuit
  dialog.warning({
    title: '提示',
    content: nextQuit ? `确定将用户「${row.username}」标记为离职吗？` : `确定取消用户「${row.username}」的离职状态吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.toggleUserQuit(row.id)
      message.success(nextQuit ? '已标记离职' : '已取消离职')
      await load()
    }
  })
}

async function remove(id: string) {
  dialog.warning({
    title: '提示',
    content: '确定删除该用户吗？',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.deleteUser(id)
      message.success('用户已删除')
      await load()
    }
  })
}

function handleImport() {
  message.info('导入功能开发中')
}

function handleExport() {
  const headers = ['用户名', '昵称', '部门', '岗位', '用户类型', '手机号', '离职', '状态', '创建时间']
  const rows = allUsers.value.map(user => [
    user.username,
    user.displayName,
    user.deptName || '-',
    '-',
    roleNames(user.roleIds).join('、') || '-',
    user.phone || '-',
    user.isQuit ? '是' : '否',
    statusMeta[user.status]?.label ?? user.status,
    user.createdAt || '-'
  ])
  const csv = [headers, ...rows]
    .map(cols => cols.map(col => `"${String(col).replace(/"/g, '""')}"`).join(','))
    .join('\n')
  const blob = new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `users_${new Date().toISOString().slice(0, 10)}.csv`
  link.click()
  URL.revokeObjectURL(url)
  message.success('导出成功')
}

function filterPending() {
  searchForm.status = 'PENDING'
  handleSearch()
}

onMounted(load)
</script>

<template>
  <PageShell title="用户管理" subtitle="维护系统账号、审核注册申请与角色分配。">
    <NAlert
      v-if="pendingCount > 0"
      type="warning"
      :bordered="false"
      class="pending-alert"
      :title="`有 ${pendingCount} 个用户待审核`"
    >
      <template #default>
        <NSpace align="center" justify="space-between" style="width: 100%">
          <span>注册申请需管理员审核通过后才能登录。</span>
          <NButton size="small" type="warning" secondary @click="filterPending">查看待审核</NButton>
        </NSpace>
      </template>
    </NAlert>

    <NCard size="small" bordered class="page-card user-mgmt-card">
      <div class="user-search-bar">
        <NForm inline label-placement="left" :show-feedback="false">
          <NFormItem label="用户名">
            <NInput
              v-model:value="searchForm.username"
              clearable
              placeholder="请输入用户名"
              class="user-search-input"
            />
          </NFormItem>
          <NFormItem label="用户类型">
            <NSelect
              v-model:value="searchForm.userType"
              clearable
              :options="userTypeOptions"
              placeholder="请选择用户类型"
              class="user-search-select"
            />
          </NFormItem>
          <NFormItem label="状态">
            <NSelect
              v-model:value="searchForm.status"
              clearable
              :options="statusOptions"
              placeholder="请选择状态"
              class="user-search-select"
            />
          </NFormItem>
          <NFormItem>
            <NSpace :size="8">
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

      <div class="user-toolbar">
        <NButton v-if="permission.can('system:user:add')" type="primary" @click="openCreate">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新增用户
        </NButton>
        <NButton @click="handleImport">
          <template #icon><NIcon><CloudUploadOutline /></NIcon></template>
          导入
        </NButton>
        <NButton @click="handleExport">
          <template #icon><NIcon><DownloadOutline /></NIcon></template>
          导出
        </NButton>
      </div>

      <NDataTable
        v-model:checked-row-keys="checkedRowKeys"
        class="data-table-framed user-mgmt-table"
        :columns="columns"
        :data="filteredUsers"
        :loading="loading"
        :row-key="row => row.id"
        :scroll-x="1300"
        bordered
        single-line
        size="small"
      />

      <div class="pagination-bar">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50]"
          show-size-picker
        />
      </div>
    </NCard>

    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑用户' : '新增用户'" style="width: 700px" :mask-closable="false">
      <NForm ref="formRef" :model="form" :rules="rules" label-placement="left" label-width="80">
        <NGrid :cols="2" :x-gap="16">
          <NGi>
            <NFormItem label="用户名" path="username">
              <NInput v-model:value="form.username" :disabled="!!editingId" placeholder="请输入用户名" />
            </NFormItem>
          </NGi>
          <NGi>
            <NFormItem v-if="!editingId" label="密码">
              <NInput v-model:value="form.password" type="password" placeholder="留空默认 Somirk@2026" show-password-on="click" />
            </NFormItem>
            <NFormItem v-else label="昵称" path="displayName">
              <NInput v-model:value="form.displayName" placeholder="请输入昵称" />
            </NFormItem>
          </NGi>
          <NGi v-if="!editingId">
            <NFormItem label="昵称" path="displayName">
              <NInput v-model:value="form.displayName" placeholder="请输入昵称" />
            </NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="邮箱">
              <NInput v-model:value="form.email" placeholder="请输入邮箱" />
            </NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="手机号">
              <NInput v-model:value="form.phone" placeholder="请输入手机号" />
            </NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="性别">
              <NRadioGroup v-model:value="form.gender">
                <NRadio :value="1">男</NRadio>
                <NRadio :value="2">女</NRadio>
                <NRadio :value="0">未知</NRadio>
              </NRadioGroup>
            </NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="角色" path="roleIds">
              <NSelect v-model:value="form.roleIds" multiple :options="roleOptions" placeholder="请选择角色" />
            </NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="状态">
              <NSwitch
                v-model:value="form.status"
                checked-value="ACTIVE"
                unchecked-value="DISABLED"
                :disabled="statusSwitchDisabled"
              >
                <template #checked>启用</template>
                <template #unchecked>禁用</template>
              </NSwitch>
            </NFormItem>
          </NGi>
        </NGrid>
        <p class="field-hint">待审核用户请使用列表中的「通过 / 拒绝」操作；不含部门、岗位等未开放模块。</p>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" @click="save">确定</NButton>
        </NSpace>
      </template>
    </NModal>
  </PageShell>
</template>

<style scoped>
.pending-alert {
  margin-bottom: 16px;
}
</style>
