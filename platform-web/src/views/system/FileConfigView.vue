<script setup lang="ts">
import { h, onMounted, ref } from 'vue'

defineProps<{ embedded?: boolean }>()
import { NAlert, NButton, NCard, NDataTable, NForm, NFormItem, NInput, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { fileConfigApi, type FileConfigItem } from '@/api/integration'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const rows = ref<FileConfigItem[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ name: '', storageType: 'local', endpoint: '', bucket: '', accessKey: '', secretKey: '', region: '', domain: '', remark: '' })
const storageOptions = [
  { label: '本地', value: 'local' }, { label: 'MinIO', value: 'minio' }, { label: '阿里云 OSS', value: 'aliyun' }, { label: '腾讯云 COS', value: 'tencent' }
]
const columns: DataTableColumns<FileConfigItem> = [
  { title: '名称', key: 'name' },
  { title: '类型', key: 'storageType' },
  { title: '主配置', key: 'master', render: row => h(NTag, { size: 'small', type: row.master ? 'success' : 'default' }, { default: () => row.master ? '是' : '否' }) },
  { title: '操作', key: 'actions', render: row => h(NSpace, null, { default: () => [
    permission.can('system:fileconfig:edit') ? h(NButton, { size: 'small', onClick: () => setMaster(row.id) }, { default: () => '设为主配置' }) : null,
    h(NButton, { size: 'small', onClick: () => test(row.id) }, { default: () => '测试' })
  ].filter(Boolean) }) }
]
async function load() {
  try {
    rows.value = await fileConfigApi.list()
  } catch (error) {
    rows.value = []
    message.error(error instanceof Error ? error.message : '加载文件存储配置失败')
  }
}
function openCreate() { editingId.value = null; form.value = { name: '', storageType: 'local', endpoint: '', bucket: '', accessKey: '', secretKey: '', region: '', domain: '', remark: '' }; showModal.value = true }
async function save() {
  if (editingId.value) await fileConfigApi.update(editingId.value, form.value)
  else await fileConfigApi.create(form.value)
  message.success('保存成功'); showModal.value = false; await load()
}
async function setMaster(id: string) { await fileConfigApi.setMaster(id); message.success('已设为主配置'); await load() }
async function test(id: string) { const res = await fileConfigApi.test(id); message.success(res.message) }
onMounted(load)
</script>
<template>
  <PageShell v-if="!embedded">
    <div class="table-toolbar" style="margin-bottom: 16px">
      <span />
      <NButton v-if="permission.can('system:fileconfig:edit')" type="primary" @click="openCreate">新增配置</NButton>
    </div>
    <NCard :bordered="false"><NDataTable :columns="columns" :data="rows" /></NCard>
    <NModal v-model:show="showModal" preset="card" title="存储配置" style="width: 560px">
      <NForm label-placement="left" label-width="100">
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="类型"><NSelect v-model:value="form.storageType" :options="storageOptions" /></NFormItem>
        <NFormItem label="Endpoint"><NInput v-model:value="form.endpoint" /></NFormItem>
        <NFormItem label="Bucket"><NInput v-model:value="form.bucket" /></NFormItem>
        <NFormItem label="AccessKey"><NInput v-model:value="form.accessKey" /></NFormItem>
        <NFormItem label="SecretKey"><NInput v-model:value="form.secretKey" type="password" show-password-on="click" /></NFormItem>
      </NForm>
      <template #footer><NSpace justify="end"><NButton @click="showModal = false">取消</NButton><NButton type="primary" @click="save">保存</NButton></NSpace></template>
    </NModal>
  </PageShell>
  <div v-else class="embedded-panel">
    <NAlert type="info" :bordered="false" style="margin-bottom: 16px">
      可维护多套存储（本地 / MinIO / OSS 等），并设置一套「主配置」供文件管理、头像上传等模块使用。
    </NAlert>
    <NSpace justify="end" style="margin-bottom: 12px">
      <NButton v-if="permission.can('system:fileconfig:edit')" type="primary" @click="openCreate">新增配置</NButton>
    </NSpace>
    <NDataTable class="data-table-framed" :columns="columns" :data="rows" :bordered="true" />
    <NModal v-model:show="showModal" preset="card" title="存储配置" style="width: 560px">
      <NForm label-placement="left" label-width="100">
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="类型"><NSelect v-model:value="form.storageType" :options="storageOptions" /></NFormItem>
        <NFormItem label="Endpoint"><NInput v-model:value="form.endpoint" /></NFormItem>
        <NFormItem label="Bucket"><NInput v-model:value="form.bucket" /></NFormItem>
        <NFormItem label="AccessKey"><NInput v-model:value="form.accessKey" /></NFormItem>
        <NFormItem label="SecretKey"><NInput v-model:value="form.secretKey" type="password" show-password-on="click" /></NFormItem>
      </NForm>
      <template #footer><NSpace justify="end"><NButton @click="showModal = false">取消</NButton><NButton type="primary" @click="save">保存</NButton></NSpace></template>
    </NModal>
  </div>
</template>

<style scoped>
.embedded-panel { padding: 16px 0; }
</style>