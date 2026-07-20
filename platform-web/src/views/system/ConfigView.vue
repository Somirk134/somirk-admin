<script setup lang="ts">
import { h, onMounted, ref } from 'vue'

defineProps<{ embedded?: boolean }>()
import { NButton, NCard, NDataTable, NForm, NFormItem, NInput, NModal, NSpace, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type SystemConfig } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const configs = ref<SystemConfig[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ configKey: '', configValue: '', name: '', remark: '' })

const columns: DataTableColumns<SystemConfig> = [
  { title: '参数键', key: 'configKey' },
  { title: '参数名', key: 'name' },
  { title: '参数值', key: 'configValue', ellipsis: { tooltip: true } },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:config:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        permission.can('system:config:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

async function load() {
  configs.value = await systemApi.configs()
}

function openCreate() {
  editingId.value = null
  form.value = { configKey: '', configValue: '', name: '', remark: '' }
  showModal.value = true
}

function openEdit(row: SystemConfig) {
  editingId.value = row.id
  form.value = { configKey: row.configKey, configValue: row.configValue, name: row.name, remark: row.remark ?? '' }
  showModal.value = true
}

async function save() {
  if (editingId.value) {
    await systemApi.updateConfig(editingId.value, form.value)
    message.success('参数已更新')
  } else {
    await systemApi.createConfig(form.value)
    message.success('参数已创建')
  }
  showModal.value = false
  await load()
}

async function remove(id: string) {
  await systemApi.deleteConfig(id)
  message.success('参数已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <PageShell v-if="!embedded" title="参数配置" subtitle="维护系统运行参数，如站点名称、默认密码等。">
    <template #extra>
      <NButton v-if="permission.can('system:config:add')" type="primary" @click="openCreate">新增参数</NButton>
    </template>
    <NCard :bordered="false">
      <NDataTable class="data-table-framed" :columns="columns" :data="configs" :bordered="true" />
    </NCard>
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑参数' : '新增参数'" style="width: 560px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="参数键"><NInput v-model:value="form.configKey" :disabled="!!editingId" placeholder="sys.site.name" /></NFormItem>
        <NFormItem label="参数名"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="参数值"><NInput v-model:value="form.configValue" type="textarea" :rows="3" /></NFormItem>
        <NFormItem label="备注"><NInput v-model:value="form.remark" type="textarea" /></NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" @click="save">保存</NButton>
        </NSpace>
      </template>
    </NModal>
  </PageShell>
  <div v-else class="embedded-panel">
    <NSpace justify="end" style="margin-bottom: 12px">
      <NButton v-if="permission.can('system:config:add')" type="primary" @click="openCreate">新增参数</NButton>
    </NSpace>
    <NDataTable class="data-table-framed" :columns="columns" :data="configs" :bordered="true" />
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑参数' : '新增参数'" style="width: 560px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="参数键"><NInput v-model:value="form.configKey" :disabled="!!editingId" placeholder="sys.site.name" /></NFormItem>
        <NFormItem label="参数名"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="参数值"><NInput v-model:value="form.configValue" type="textarea" :rows="3" /></NFormItem>
        <NFormItem label="备注"><NInput v-model:value="form.remark" type="textarea" /></NFormItem>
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

<style scoped>
.embedded-panel { padding: 16px 0; }
</style>
