<script setup lang="ts">
import { computed, h, onMounted, ref } from 'vue'
import { NButton, NDataTable, NForm, NFormItem, NInput, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { systemApi, type SystemDept, type SystemRole, type SystemUser } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const users = ref<SystemUser[]>([])
const roles = ref<SystemRole[]>([])
const depts = ref<SystemDept[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({
  username: '',
  password: '',
  displayName: '',
  email: '',
  status: 'ACTIVE',
  deptId: null as string | null,
  roleIds: [] as string[]
})

const deptOptions = computed(() => depts.value.map(d => ({ label: d.name, value: d.id })))
const roleOptions = computed(() => roles.value.map(r => ({ label: r.name, value: r.id })))

const columns: DataTableColumns<SystemUser> = [
  { title: '用户名', key: 'username' },
  { title: '姓名', key: 'displayName' },
  { title: '邮箱', key: 'email' },
  { title: '部门', key: 'deptName' },
  { title: '状态', key: 'status', render: row => h(NTag, { size: 'small', type: row.status === 'ACTIVE' ? 'success' : 'warning' }, { default: () => row.status }) },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:user:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        permission.can('system:user:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

async function load() {
  const [userRows, roleRows, deptRows] = await Promise.all([systemApi.users(), systemApi.roles(), systemApi.depts()])
  users.value = userRows
  roles.value = roleRows
  depts.value = deptRows
}

function resetForm() {
  form.value = { username: '', password: '', displayName: '', email: '', status: 'ACTIVE', deptId: null, roleIds: [] }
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
    status: row.status,
    deptId: row.deptId,
    roleIds: [...row.roleIds]
  }
  showModal.value = true
}

async function save() {
  const payload = { ...form.value }
  if (editingId.value) {
    await systemApi.updateUser(editingId.value, payload)
    message.success('用户已更新')
  } else {
    await systemApi.createUser(payload)
    message.success('用户已创建')
  }
  showModal.value = false
  await load()
}

async function remove(id: string) {
  await systemApi.deleteUser(id)
  message.success('用户已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="content-stack">
    <header class="page-heading">
      <div>
        <span class="eyebrow">SYSTEM</span>
        <h1>用户管理</h1>
        <p>维护系统账号、部门归属与角色分配。</p>
      </div>
      <NButton v-if="permission.can('system:user:add')" type="primary" @click="openCreate">新增用户</NButton>
    </header>
    <section class="surface-card admin-table">
      <NDataTable :columns="columns" :data="users" :bordered="false" />
    </section>
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑用户' : '新增用户'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="用户名"><NInput v-model:value="form.username" :disabled="!!editingId" /></NFormItem>
        <NFormItem label="密码"><NInput v-model:value="form.password" type="password" :placeholder="editingId ? '留空则不修改' : '默认 Somirk@2026'" /></NFormItem>
        <NFormItem label="姓名"><NInput v-model:value="form.displayName" /></NFormItem>
        <NFormItem label="邮箱"><NInput v-model:value="form.email" /></NFormItem>
        <NFormItem label="部门"><NSelect v-model:value="form.deptId" clearable :options="deptOptions" /></NFormItem>
        <NFormItem label="角色"><NSelect v-model:value="form.roleIds" multiple :options="roleOptions" /></NFormItem>
        <NFormItem label="状态"><NSelect v-model:value="form.status" :options="[{ label: 'ACTIVE', value: 'ACTIVE' }, { label: 'DISABLED', value: 'DISABLED' }]" /></NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" @click="save">保存</NButton>
        </NSpace>
      </template>
    </NModal>
  </div>
</template>
