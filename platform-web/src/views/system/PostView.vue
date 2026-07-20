<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NCard, NDataTable, NForm, NFormItem, NInput, NInputNumber, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type SystemPost } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const posts = ref<SystemPost[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ code: '', name: '', sort: 0, status: 'ACTIVE' })

const columns: DataTableColumns<SystemPost> = [
  { title: '编码', key: 'code' },
  { title: '名称', key: 'name' },
  { title: '排序', key: 'sort' },
  { title: '状态', key: 'status', render: row => h(NTag, { size: 'small', type: row.status === 'ACTIVE' ? 'success' : 'warning' }, { default: () => row.status }) },
  { title: '操作', key: 'actions', render: row => h(NSpace, null, { default: () => [
    permission.can('system:post:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
    permission.can('system:post:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
  ].filter(Boolean) }) }
]

async function load() { posts.value = await systemApi.posts() }
function openCreate() { editingId.value = null; form.value = { code: '', name: '', sort: 0, status: 'ACTIVE' }; showModal.value = true }
function openEdit(row: SystemPost) { editingId.value = row.id; form.value = { code: row.code, name: row.name, sort: row.sort, status: row.status }; showModal.value = true }
async function save() {
  if (editingId.value) { await systemApi.updatePost(editingId.value, form.value); message.success('岗位已更新') }
  else { await systemApi.createPost(form.value); message.success('岗位已创建') }
  showModal.value = false; await load()
}
async function remove(id: string) { await systemApi.deletePost(id); message.success('岗位已删除'); await load() }
onMounted(load)
</script>
<template>
  <PageShell title="岗位管理" subtitle="维护岗位信息，供用户关联使用。">
    <template #extra><NButton v-if="permission.can('system:post:add')" type="primary" @click="openCreate">新增岗位</NButton></template>
    <NCard :bordered="false"><NDataTable :columns="columns" :data="posts" :bordered="false" /></NCard>
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑岗位' : '新增岗位'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="编码"><NInput v-model:value="form.code" /></NFormItem>
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="排序"><NInputNumber v-model:value="form.sort" :min="0" /></NFormItem>
        <NFormItem label="状态"><NSelect v-model:value="form.status" :options="[{ label: 'ACTIVE', value: 'ACTIVE' }, { label: 'DISABLED', value: 'DISABLED' }]" /></NFormItem>
      </NForm>
      <template #footer><NSpace justify="end"><NButton @click="showModal = false">取消</NButton><NButton type="primary" @click="save">保存</NButton></NSpace></template>
    </NModal>
  </PageShell>
</template>