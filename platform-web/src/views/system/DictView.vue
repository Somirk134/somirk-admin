<script setup lang="ts">
import { computed, h, onMounted, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDropdown,
  NEmpty,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NModal,
  NSelect,
  NSpace,
  NSpin,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns,
  type DropdownOption
} from 'naive-ui'
import { AddOutline, CreateOutline, EllipsisHorizontalOutline, SearchOutline, TrashOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type DictData, type DictType } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const types = ref<DictType[]>([])
const dataRows = ref<DictData[]>([])
const selectedType = ref<DictType | null>(null)
const typeKeyword = ref('')
const dataKeyword = ref('')
const typesLoading = ref(false)
const dataLoading = ref(false)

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

const statusMeta: Record<string, { label: string; type: 'success' | 'warning' }> = {
  ACTIVE: { label: '正常', type: 'success' },
  DISABLED: { label: '停用', type: 'warning' }
}

const filteredTypes = computed(() => {
  const keyword = typeKeyword.value.trim().toLowerCase()
  if (!keyword) return types.value
  return types.value.filter(item =>
    item.code.toLowerCase().includes(keyword) || item.name.toLowerCase().includes(keyword)
  )
})

const filteredDataRows = computed(() => {
  const keyword = dataKeyword.value.trim().toLowerCase()
  if (!keyword) return dataRows.value
  return dataRows.value.filter(item =>
    item.label.toLowerCase().includes(keyword) ||
    item.value.toLowerCase().includes(keyword) ||
    (item.remark ?? '').toLowerCase().includes(keyword)
  )
})

const typeMenuOptions = computed<DropdownOption[]>(() => [
  { label: '编辑', key: 'edit', disabled: !permission.can('system:dict:edit') },
  { label: '删除', key: 'delete', disabled: !permission.can('system:dict:delete') }
])

const dataColumns = computed<DataTableColumns<DictData>>(() => [
  { title: '标签', key: 'label', width: 140, ellipsis: { tooltip: true } },
  { title: '值', key: 'value', width: 140, ellipsis: { tooltip: true } },
  { title: '排序', key: 'sort', width: 80, align: 'center' },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: row => {
      const meta = statusMeta[row.status] ?? { label: row.status, type: 'default' as const }
      return h(NTag, { size: 'small', type: meta.type, bordered: false }, { default: () => meta.label })
    }
  },
  { title: '备注', key: 'remark', ellipsis: { tooltip: true } },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    fixed: 'right',
    render: row => h(NSpace, { size: 'small' }, {
      default: () => [
        permission.can('system:dict:edit')
          ? h(NButton, { size: 'small', quaternary: true, type: 'primary', onClick: () => openEditData(row) }, { default: () => '编辑' })
          : null,
        permission.can('system:dict:delete')
          ? h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => confirmRemoveData(row) }, { default: () => '删除' })
          : null
      ].filter(Boolean)
    })
  }
])

async function loadTypes(keepSelection = true) {
  typesLoading.value = true
  try {
    types.value = await systemApi.dictTypes()
    if (!types.value.length) {
      selectedType.value = null
      dataRows.value = []
      return
    }
    const currentId = keepSelection ? selectedType.value?.id : null
    const next = types.value.find(item => item.id === currentId) ?? types.value[0]
    await selectType(next)
  } finally {
    typesLoading.value = false
  }
}

async function selectType(row: DictType) {
  selectedType.value = row
  dataKeyword.value = ''
  dataLoading.value = true
  try {
    dataRows.value = await systemApi.dictData(row.code)
  } finally {
    dataLoading.value = false
  }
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
  if (!typeForm.value.code.trim() || !typeForm.value.name.trim()) {
    message.warning('请填写编码和名称')
    return
  }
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

function confirmRemoveType(row: DictType) {
  dialog.warning({
    title: '删除字典类型',
    content: `确定删除「${row.name}」吗？其下字典数据将一并移除。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.deleteDictType(row.id)
      if (selectedType.value?.id === row.id) {
        selectedType.value = null
        dataRows.value = []
      }
      message.success('字典类型已删除')
      await loadTypes(false)
    }
  })
}

function handleTypeMenu(key: string, row: DictType) {
  if (key === 'edit') openEditType(row)
  if (key === 'delete') confirmRemoveType(row)
}

function openCreateData() {
  if (!selectedType.value) return
  editingDataId.value = null
  dataForm.value = {
    typeCode: selectedType.value.code,
    label: '',
    value: '',
    sort: dataRows.value.length + 1,
    status: 'ACTIVE',
    remark: ''
  }
  showDataModal.value = true
}

function openEditData(row: DictData) {
  editingDataId.value = row.id
  dataForm.value = {
    typeCode: row.typeCode,
    label: row.label,
    value: row.value,
    sort: row.sort,
    status: row.status,
    remark: row.remark ?? ''
  }
  showDataModal.value = true
}

async function saveData() {
  if (!dataForm.value.label.trim() || !dataForm.value.value.trim()) {
    message.warning('请填写标签和值')
    return
  }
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

function confirmRemoveData(row: DictData) {
  dialog.warning({
    title: '删除字典数据',
    content: `确定删除「${row.label}」吗？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.deleteDictData(row.id)
      message.success('字典数据已删除')
      if (selectedType.value) await selectType(selectedType.value)
    }
  })
}

onMounted(() => loadTypes())
</script>

<template>
  <PageShell title="字典管理" subtitle="左侧选择字典类型，右侧维护该类型下的字典数据。">
    <NCard class="dict-page-card page-card" :bordered="false">
      <div class="dict-layout">
        <aside class="dict-sidebar">
          <div class="dict-sidebar-header">
            <span class="dict-sidebar-title">字典类型</span>
            <NButton
              v-if="permission.can('system:dict:add')"
              quaternary
              circle
              size="small"
              @click="openCreateType"
            >
              <template #icon><NIcon :component="AddOutline" /></template>
            </NButton>
          </div>

          <NInput v-model:value="typeKeyword" placeholder="搜索编码或名称" clearable size="small">
            <template #prefix><NIcon :component="SearchOutline" /></template>
          </NInput>

          <NSpin :show="typesLoading" class="dict-type-spin">
            <div class="dict-type-list">
              <button
                v-for="item in filteredTypes"
                :key="item.id"
                type="button"
                class="dict-type-item"
                :class="{ active: selectedType?.id === item.id }"
                @click="selectType(item)"
              >
                <div class="dict-type-main">
                  <span class="dict-type-name">{{ item.name }}</span>
                  <code class="dict-type-code">{{ item.code }}</code>
                </div>
                <div class="dict-type-meta">
                  <NTag size="small" :type="statusMeta[item.status]?.type ?? 'default'" :bordered="false">
                    {{ statusMeta[item.status]?.label ?? item.status }}
                  </NTag>
                  <NDropdown
                    trigger="click"
                    :options="typeMenuOptions"
                    @select="key => handleTypeMenu(String(key), item)"
                  >
                    <NButton quaternary circle size="tiny" class="dict-type-more" @click.stop>
                      <template #icon><NIcon :component="EllipsisHorizontalOutline" /></template>
                    </NButton>
                  </NDropdown>
                </div>
              </button>

              <NEmpty
                v-if="!filteredTypes.length && !typesLoading"
                size="small"
                :description="typeKeyword ? '没有匹配的字典类型' : '暂无字典类型'"
                class="dict-empty"
              />
            </div>
          </NSpin>
        </aside>

        <main class="dict-main">
          <template v-if="selectedType">
            <div class="dict-main-header">
              <div class="dict-main-title">
                <h3>{{ selectedType.name }}</h3>
                <code>{{ selectedType.code }}</code>
                <NTag size="small" :type="statusMeta[selectedType.status]?.type ?? 'default'" :bordered="false">
                  {{ statusMeta[selectedType.status]?.label ?? selectedType.status }}
                </NTag>
              </div>
              <NSpace>
                <NButton
                  v-if="permission.can('system:dict:edit')"
                  size="small"
                  @click="openEditType(selectedType)"
                >
                  <template #icon><NIcon :component="CreateOutline" /></template>
                  编辑类型
                </NButton>
                <NButton
                  v-if="permission.can('system:dict:add')"
                  type="primary"
                  size="small"
                  @click="openCreateData"
                >
                  <template #icon><NIcon :component="AddOutline" /></template>
                  新增数据
                </NButton>
              </NSpace>
            </div>

            <p v-if="selectedType.remark" class="dict-remark">{{ selectedType.remark }}</p>

            <div class="dict-toolbar">
              <NInput
                v-model:value="dataKeyword"
                placeholder="搜索标签、值或备注"
                clearable
                size="small"
                style="width: 240px"
              >
                <template #prefix><NIcon :component="SearchOutline" /></template>
              </NInput>
              <span class="dict-count">共 {{ filteredDataRows.length }} 条</span>
            </div>

            <NSpin :show="dataLoading">
              <NDataTable
                class="data-table-framed"
                :columns="dataColumns"
                :data="filteredDataRows"
                :bordered="false"
                size="small"
                :row-key="row => row.id"
              />
              <NEmpty
                v-if="!dataLoading && !filteredDataRows.length"
                size="small"
                :description="dataKeyword ? '没有匹配的字典数据' : '该类型下暂无字典数据'"
                class="dict-data-empty"
              />
            </NSpin>
          </template>

          <div v-else class="dict-placeholder">
            <NEmpty description="请从左侧选择字典类型" />
          </div>
        </main>
      </div>
    </NCard>

    <NModal v-model:show="showTypeModal" preset="card" :title="editingTypeId ? '编辑字典类型' : '新增字典类型'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="编码" required>
          <NInput v-model:value="typeForm.code" :disabled="!!editingTypeId" placeholder="如 sys_user_status" />
        </NFormItem>
        <NFormItem label="名称" required>
          <NInput v-model:value="typeForm.name" placeholder="如 用户状态" />
        </NFormItem>
        <NFormItem label="状态">
          <NSelect v-model:value="typeForm.status" :options="statusOptions" />
        </NFormItem>
        <NFormItem label="备注">
          <NInput v-model:value="typeForm.remark" type="textarea" :rows="3" placeholder="可选" />
        </NFormItem>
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
        <NFormItem label="类型">
          <NInput v-model:value="dataForm.typeCode" disabled />
        </NFormItem>
        <NFormItem label="标签" required>
          <NInput v-model:value="dataForm.label" placeholder="显示文本" />
        </NFormItem>
        <NFormItem label="值" required>
          <NInput v-model:value="dataForm.value" placeholder="实际存储值" />
        </NFormItem>
        <NFormItem label="排序">
          <NInputNumber v-model:value="dataForm.sort" :min="0" style="width: 100%" />
        </NFormItem>
        <NFormItem label="状态">
          <NSelect v-model:value="dataForm.status" :options="statusOptions" />
        </NFormItem>
        <NFormItem label="备注">
          <NInput v-model:value="dataForm.remark" type="textarea" :rows="3" placeholder="可选" />
        </NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showDataModal = false">取消</NButton>
          <NButton type="primary" @click="saveData">保存</NButton>
        </NSpace>
      </template>
    </NModal>
  </PageShell>
</template>

<style scoped>
.dict-page-card :deep(.n-card__content) {
  padding: 0;
}

.dict-layout {
  display: flex;
  min-height: calc(100vh - 220px);
}

.dict-sidebar {
  width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  border-right: 1px solid #e5e7eb;
  background: #fafafa;
}

body.dark-theme .dict-sidebar {
  background: #141418;
  border-right-color: #3f3f46;
}

.dict-sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.dict-sidebar-title {
  font-size: 14px;
  font-weight: 600;
  color: #111827;
}

body.dark-theme .dict-sidebar-title {
  color: #f4f4f5;
}

.dict-type-spin {
  flex: 1;
  min-height: 0;
}

.dict-type-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  max-height: calc(100vh - 300px);
  overflow-y: auto;
  padding-right: 2px;
}

.dict-type-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
  padding: 10px 12px;
  border: 1px solid transparent;
  border-radius: 10px;
  background: #ffffff;
  cursor: pointer;
  text-align: left;
  transition: border-color 0.2s, background-color 0.2s, box-shadow 0.2s;
}

body.dark-theme .dict-type-item {
  background: #18181c;
}

.dict-type-item:hover {
  border-color: #e5e7eb;
  box-shadow: 0 1px 2px rgb(0 0 0 / 0.04);
}

.dict-type-item.active {
  border-color: color-mix(in srgb, var(--primary-color, #18a058) 35%, #e5e7eb);
  background: color-mix(in srgb, var(--primary-color, #18a058) 8%, #ffffff);
}

body.dark-theme .dict-type-item.active {
  border-color: color-mix(in srgb, var(--primary-color, #18a058) 45%, #3f3f46);
  background: color-mix(in srgb, var(--primary-color, #18a058) 12%, #18181c);
}

.dict-type-main {
  min-width: 0;
  flex: 1;
}

.dict-type-name {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #111827;
  margin-bottom: 4px;
}

body.dark-theme .dict-type-name {
  color: #f4f4f5;
}

.dict-type-code {
  display: block;
  font-size: 12px;
  color: #6b7280;
  word-break: break-all;
}

body.dark-theme .dict-type-code {
  color: #a1a1aa;
}

.dict-type-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  flex-shrink: 0;
}

.dict-type-more {
  opacity: 0;
  transition: opacity 0.2s;
}

.dict-type-item:hover .dict-type-more,
.dict-type-item.active .dict-type-more {
  opacity: 1;
}

.dict-main {
  flex: 1;
  min-width: 0;
  padding: 16px 20px;
  background: #ffffff;
}

body.dark-theme .dict-main {
  background: #18181c;
}

.dict-main-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
}

.dict-main-title {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.dict-main-title h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
  color: #111827;
}

body.dark-theme .dict-main-title h3 {
  color: #f4f4f5;
}

.dict-main-title code {
  font-size: 12px;
  color: #6b7280;
  background: #f3f4f6;
  padding: 2px 8px;
  border-radius: 6px;
}

body.dark-theme .dict-main-title code {
  color: #d4d4d8;
  background: #27272a;
}

.dict-remark {
  margin: 0 0 12px;
  font-size: 13px;
  color: #6b7280;
}

body.dark-theme .dict-remark {
  color: #a1a1aa;
}

.dict-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.dict-count {
  font-size: 13px;
  color: #9ca3af;
}

.dict-placeholder,
.dict-data-empty,
.dict-empty {
  padding: 48px 0;
}

.dict-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 360px;
}
</style>
