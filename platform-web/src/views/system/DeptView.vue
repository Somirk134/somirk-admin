<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NDataTable, NForm, NFormItem, NInput, NInputNumber, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { systemApi, type SystemDept } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const depts = ref<SystemDept[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ parentId: null as string | null, name: '', sort: 0, status: 'ACTIVE' })

const parentOptions = () => depts.value.map(d => ({ label: d.name, value: d.id }))

const columns: DataTableColumns<SystemDept> = [
  { title: '名称', key: 'name' },
  { title: '排序', key: 'sort' },
  { title: '状态', key: 'status', render: row => h(NTag, { size: 'small', type: row.status === 'ACTIVE' ? 'success' : 'warning' }, { default: () => row.status }) },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:dept:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        permission.can('system:dept:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

async function load() {
  depts.value = await systemApi.depts()
}

function openCreate() {
  editingId.value = null
  form.value = { parentId: null, name: '', sort: 0, status: 'ACTIVE' }
  showModal.value = true
}

function openEdit(row: SystemDept) {
  editingId.value = row.id
  form.value = { parentId: row.parentId, name: row.name, sort: row.sort, status: row.status }
  showModal.value = true
}

async function save() {
  if (editingId.value) {
    await systemApi.updateDept(editingId.value, form.value)
    message.success('部门已更新')
  } else {
    await systemApi.createDept(form.value)
    message.success('部门已创建')
  }
  showModal.value = false
  await load()
}

async function remove(id: string) {
  await systemApi.deleteDept(id)
  message.success('部门已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="content-stack">
    <header class="page-heading">
      <div>
        <span class="eyebrow">SYSTEM</span>
        <h1>部门管理</h1>
        <p>维护组织架构，供用户归属使用。</p>
      </div>
      <NButton v-if="permission.can('system:dept:add')" type="primary" @click="openCreate">新增部门</NButton>
    </header>
    <section class="surface-card admin-table">
      <NDataTable :columns="columns" :data="depts" :bordered="false" />
    </section>
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑部门' : '新增部门'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="上级"><NSelect v-model:value="form.parentId" clearable :options="parentOptions()" /></NFormItem>
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="排序"><NInputNumber v-model:value="form.sort" :min="0" /></NFormItem>
        <NFormItem label="状态">
          <NSelect v-model:value="form.status" :options="[{ label: 'ACTIVE', value: 'ACTIVE' }, { label: 'DISABLED', value: 'DISABLED' }]" />
        </NFormItem>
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
