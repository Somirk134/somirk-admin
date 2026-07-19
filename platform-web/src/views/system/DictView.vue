<script setup lang="ts">
import { computed, h, onMounted, ref } from 'vue'
import { NButton, NDataTable, NForm, NFormItem, NGrid, NGridItem, NInput, NInputNumber, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { systemApi, type DictData, type DictType } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const types = ref<DictType[]>([])
const dataRows = ref<DictData[]>([])
const selectedType = ref<DictType | null>(null)
const showTypeModal = ref(false)
const showDataModal = ref(false)
const editingTypeId = ref<string | null>(null)
const editingDataId = ref<string | null>(null)
const typeForm = ref({ code: '', name: '', status: 'ACTIVE', remark: '' })
const dataForm = ref({ typeCode: '', label: '', value: '', sort: 0, status: 'ACTIVE', remark: '' })

const statusOptions = [
  { label: '正常', value: 'ACTIVE' },
  { label: '停用', value: 'DISABLED' }
]

const typeColumns: DataTableColumns<DictType> = [
  { title: '编码', key: 'code' },
  { title: '名称', key: 'name' },
  {
    title: '状态',
    key: 'status',
    render: row => h(NTag, { size: 'small', type: row.status === 'ACTIVE' ? 'success' : 'warning' }, { default: () => row.status })
  },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        h(NButton, { size: 'small', onClick: () => selectType(row) }, { default: () => '数据' }),
        permission.can('system:dict:edit') ? h(NButton, { size: 'small', onClick: () => openEditType(row) }, { default: () => '编辑' }) : null,
        permission.can('system:dict:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => removeType(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

const dataColumns = computed<DataTableColumns<DictData>>(() => [
  { title: '标签', key: 'label' },
  { title: '值', key: 'value' },
  { title: '排序', key: 'sort' },
  {
    title: '状态',
    key: 'status',
    render: row => h(NTag, { size: 'small', type: row.status === 'ACTIVE' ? 'success' : 'warning' }, { default: () => row.status })
  },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:dict:edit') ? h(NButton, { size: 'small', onClick: () => openEditData(row) }, { default: () => '编辑' }) : null,
        permission.can('system:dict:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => removeData(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
])

async function loadTypes() {
  types.value = await systemApi.dictTypes()
  if (!selectedType.value && types.value.length) {
    await selectType(types.value[0])
  }
}

async function selectType(row: DictType) {
  selectedType.value = row
  dataRows.value = await systemApi.dictData(row.code)
}

function openCreateType() {
  editingTypeId.value = null
  typeForm.value = { code: '', name: '', status: 'ACTIVE', remark: '' }
  showTypeModal.value = true
}

function openEditType(row: DictType) {
  editingTypeId.value = row.id
  typeForm.value = { code: row.code, name: row.name, status: row.status, remark: row.remark ?? '' }
  showTypeModal.value = true
}

async function saveType() {
  if (editingTypeId.value) {
    await systemApi.updateDictType(editingTypeId.value, typeForm.value)
    message.success('字典类型已更新')
  } else {
    await systemApi.createDictType(typeForm.value)
    message.success('字典类型已创建')
  }
  showTypeModal.value = false
  await loadTypes()
}

async function removeType(id: string) {
  await systemApi.deleteDictType(id)
  if (selectedType.value?.id === id) {
    selectedType.value = null
    dataRows.value = []
  }
  message.success('字典类型已删除')
  await loadTypes()
}

function openCreateData() {
  if (!selectedType.value) return
  editingDataId.value = null
  dataForm.value = { typeCode: selectedType.value.code, label: '', value: '', sort: 0, status: 'ACTIVE', remark: '' }
  showDataModal.value = true
}

function openEditData(row: DictData) {
  editingDataId.value = row.id
  dataForm.value = { typeCode: row.typeCode, label: row.label, value: row.value, sort: row.sort, status: row.status, remark: row.remark ?? '' }
  showDataModal.value = true
}

async function saveData() {
  if (editingDataId.value) {
    await systemApi.updateDictData(editingDataId.value, dataForm.value)
    message.success('字典数据已更新')
  } else {
    await systemApi.createDictData(dataForm.value)
    message.success('字典数据已创建')
  }
  showDataModal.value = false
  if (selectedType.value) await selectType(selectedType.value)
}

async function removeData(id: string) {
  await systemApi.deleteDictData(id)
  message.success('字典数据已删除')
  if (selectedType.value) await selectType(selectedType.value)
}

onMounted(loadTypes)
</script>

<template>
  <div class="content-stack">
    <header class="page-heading">
      <div>
        <span class="eyebrow">SYSTEM</span>
        <h1>字典管理</h1>
        <p>维护字典类型与字典数据，供全站下拉选项复用。</p>
      </div>
      <NButton v-if="permission.can('system:dict:add')" type="primary" @click="openCreateType">新增类型</NButton>
    </header>
    <NGrid :cols="2" :x-gap="16">
      <NGridItem>
        <section class="surface-card admin-table">
          <h3 class="panel-title">字典类型</h3>
          <NDataTable :columns="typeColumns" :data="types" :bordered="false" :row-key="row => row.id" />
        </section>
      </NGridItem>
      <NGridItem>
        <section class="surface-card admin-table">
          <div class="panel-heading">
            <h3 class="panel-title">字典数据{{ selectedType ? ` · ${selectedType.name}` : '' }}</h3>
            <NButton v-if="selectedType && permission.can('system:dict:add')" size="small" type="primary" @click="openCreateData">新增数据</NButton>
          </div>
          <NDataTable :columns="dataColumns" :data="dataRows" :bordered="false" />
        </section>
      </NGridItem>
    </NGrid>

    <NModal v-model:show="showTypeModal" preset="card" :title="editingTypeId ? '编辑字典类型' : '新增字典类型'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="编码"><NInput v-model:value="typeForm.code" :disabled="!!editingTypeId" /></NFormItem>
        <NFormItem label="名称"><NInput v-model:value="typeForm.name" /></NFormItem>
        <NFormItem label="状态"><NSelect v-model:value="typeForm.status" :options="statusOptions" /></NFormItem>
        <NFormItem label="备注"><NInput v-model:value="typeForm.remark" type="textarea" /></NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showTypeModal = false">取消</NButton>
          <NButton type="primary" @click="saveType">保存</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="showDataModal" preset="card" :title="editingDataId ? '编辑字典数据' : '新增字典数据'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="类型"><NInput v-model:value="dataForm.typeCode" disabled /></NFormItem>
        <NFormItem label="标签"><NInput v-model:value="dataForm.label" /></NFormItem>
        <NFormItem label="值"><NInput v-model:value="dataForm.value" /></NFormItem>
        <NFormItem label="排序"><NInputNumber v-model:value="dataForm.sort" :min="0" /></NFormItem>
        <NFormItem label="状态"><NSelect v-model:value="dataForm.status" :options="statusOptions" /></NFormItem>
        <NFormItem label="备注"><NInput v-model:value="dataForm.remark" type="textarea" /></NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showDataModal = false">取消</NButton>
          <NButton type="primary" @click="saveData">保存</NButton>
        </NSpace>
      </template>
    </NModal>
  </div>
</template>

<style scoped>
.panel-title { margin: 0 0 12px; font-size: 15px; }
.panel-heading { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.panel-heading .panel-title { margin: 0; }
</style>
