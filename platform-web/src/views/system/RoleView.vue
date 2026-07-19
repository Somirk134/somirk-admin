<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NDataTable, NForm, NFormItem, NInput, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { systemApi, type SystemRole } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const roles = ref<SystemRole[]>([])
const permissionOptions = ref<{ label: string; value: string }[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ code: '', name: '', permissionCodes: [] as string[] })

const columns: DataTableColumns<SystemRole> = [
  { title: '编码', key: 'code' },
  { title: '名称', key: 'name' },
  { title: '成员数', key: 'memberCount' },
  { title: '内置', key: 'builtIn', render: row => h(NTag, { size: 'small' }, { default: () => (row.builtIn ? '是' : '否') }) },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:role:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        !row.builtIn && permission.can('system:role:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

async function load() {
  const [roleRows, codes] = await Promise.all([systemApi.roles(), systemApi.permissions()])
  roles.value = roleRows
  permissionOptions.value = codes.map(code => ({ label: code, value: code }))
}

function openCreate() {
  editingId.value = null
  form.value = { code: '', name: '', permissionCodes: [] }
  showModal.value = true
}

function openEdit(row: SystemRole) {
  editingId.value = row.id
  form.value = { code: row.code, name: row.name, permissionCodes: [...row.permissionCodes] }
  showModal.value = true
}

async function save() {
  if (editingId.value) {
    await systemApi.updateRole(editingId.value, form.value)
    message.success('角色已更新')
  } else {
    await systemApi.createRole(form.value)
    message.success('角色已创建')
  }
  showModal.value = false
  await load()
}

async function remove(id: string) {
  await systemApi.deleteRole(id)
  message.success('角色已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="content-stack">
    <header class="page-heading">
      <div>
        <span class="eyebrow">SYSTEM</span>
        <h1>角色管理</h1>
        <p>配置角色与权限码的绑定关系。</p>
      </div>
      <NButton v-if="permission.can('system:role:add')" type="primary" @click="openCreate">新增角色</NButton>
    </header>
    <section class="surface-card admin-table">
      <NDataTable :columns="columns" :data="roles" :bordered="false" />
    </section>
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑角色' : '新增角色'" style="width: 560px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="编码"><NInput v-model:value="form.code" /></NFormItem>
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="权限"><NSelect v-model:value="form.permissionCodes" multiple filterable :options="permissionOptions" /></NFormItem>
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
