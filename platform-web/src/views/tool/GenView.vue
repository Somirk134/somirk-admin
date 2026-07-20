<script setup lang="ts">
import { computed, h, onMounted, reactive, ref, type VNode } from 'vue'
import {
  NAlert,
  NButton,
  NCard,
  NCode,
  NDataTable,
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
  NStep,
  NSteps,
  NSwitch,
  NTabPane,
  NTabs,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns
} from 'naive-ui'
import {
  ChevronBackOutline,
  ChevronForwardOutline,
  CloudDownloadOutline,
  CodeSlashOutline,
  CopyOutline,
  DownloadOutline,
  RefreshOutline,
  SearchOutline,
  SettingsOutline,
  TrashOutline
} from '@vicons/ionicons5'
import {
  codegenApi,
  type CodegenFile,
  type DatabaseTable,
  type GenColumn,
  type GenPreset,
  type GenTable,
  type HtmlType
} from '@/api/codegen'
import { systemApi } from '@/api/system'
import { JAVA_TYPE_OPTIONS, languageFromFileName } from '@/utils/codegen-templates'
import { downloadZip } from '@/utils/download-zip'
import { isMarkdownFile, renderMarkdown } from '@/utils/render-markdown'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const presetOptions = [
  { label: '全栈（后端 + 前端 + 文档）', value: 'fullstack' },
  { label: '仅后端（Entity / Service / Controller）', value: 'backend' },
  { label: '仅前端（API + 页面）', value: 'frontend' },
  { label: '仅 API 类型定义', value: 'api-only' }
]

const htmlTypeOptions = [
  { label: '文本框', value: 'input' },
  { label: '文本域', value: 'textarea' },
  { label: '下拉', value: 'select' },
  { label: '单选', value: 'radio' },
  { label: '复选', value: 'checkbox' },
  { label: '日期', value: 'datetime' },
  { label: '开关', value: 'switch' },
  { label: '富文本', value: 'editor' },
  { label: '图片', value: 'imageUpload' },
  { label: '文件', value: 'fileUpload' }
]

const javaTypeOptions = JAVA_TYPE_OPTIONS.map(value => ({ label: value, value }))

const genTypeOptions = [
  { label: '单表 CRUD', value: 'crud' },
  { label: '树表（预留）', value: 'tree' }
]

const parentMenuOptions = [
  { label: '系统管理', value: 'nav-system' },
  { label: '开发工具', value: 'nav-dev' },
  { label: '消息中心', value: 'nav-message' },
  { label: '根目录', value: '' }
]

const queryTypeOptions = [
  { label: '=', value: 'EQ' },
  { label: 'LIKE', value: 'LIKE' },
  { label: '>', value: 'GT' },
  { label: '<', value: 'LT' },
  { label: '区间', value: 'BETWEEN' }
]

const searchForm = reactive({ tableName: '' })
const tableData = ref<GenTable[]>([])
const loading = ref(false)
const selectedIds = ref<string[]>([])
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const showImportModal = ref(false)
const importSearch = reactive({ tableName: '' })
const importLoading = ref(false)
const dbTables = ref<DatabaseTable[]>([])
const selectedTableNames = ref<string[]>([])
const importPagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const showEditModal = ref(false)
const editForm = ref<GenTable | null>(null)

const showPreviewModal = ref(false)
const previewFiles = ref<CodegenFile[]>([])
const previewTab = ref('')
const previewTabsEl = ref<HTMLElement | null>(null)

const showGenerateModal = ref(false)
const generateTarget = ref<GenTable | null>(null)
const generateMode = ref<'scaffold' | 'download'>('scaffold')

const resultChecklist = ref<Array<{ step: number; title: string; detail: string }>>([])
const dictTypeOptions = ref<Array<{ label: string; value: string }>>([])

const presetLabel = (value: GenPreset) => presetOptions.find(item => item.value === value)?.label ?? value

function renderBoolSwitch(
  row: GenColumn,
  key: 'isInsert' | 'isRequired' | 'isList' | 'isEdit' | 'isQuery'
) {
  return h(NSwitch, {
    value: row[key] === 1,
    size: 'small',
    onUpdateValue: (v: boolean) => { row[key] = v ? 1 : 0 }
  })
}

function renderCellSelect<T extends string>(options: {
  value: T | null | undefined
  selectOptions: Array<{ label: string; value: string }>
  width: number
  clearable?: boolean
  disabled?: boolean
  placeholder?: string
  onUpdateValue: (value: T | null) => void
}) {
  return h(NSelect, {
    size: 'small',
    consistentMenuWidth: false,
    style: { width: `${options.width}px` },
    value: options.value ?? null,
    options: options.selectOptions,
    clearable: options.clearable,
    disabled: options.disabled,
    placeholder: options.placeholder,
    onUpdateValue: (v: T | null) => options.onUpdateValue(v)
  })
}

const columns: DataTableColumns<GenTable> = [
  { type: 'selection' },
  { title: '表名', key: 'tableName', width: 160 },
  { title: '说明', key: 'tableComment', width: 140 },
  { title: '类名', key: 'className', width: 120 },
  { title: '模块', key: 'moduleName', width: 90 },
  {
    title: '预设',
    key: 'preset',
    width: 120,
    render: row => h(NTag, { size: 'small', type: 'info', bordered: false }, { default: () => presetLabel(row.preset) })
  },
  { title: '作者', key: 'author', width: 100 },
  { title: '创建时间', key: 'createTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 420,
    fixed: 'right',
    render: row => {
      const buttons: VNode[] = []
      if (permission.can('dev:codegen:preview')) {
        buttons.push(h(NButton, { size: 'small', onClick: () => openPreview(row) }, { default: () => '预览' }))
      }
      if (permission.can('dev:codegen:edit')) {
        buttons.push(h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '配置' }))
        buttons.push(h(NButton, { size: 'small', onClick: () => handleSync(row) }, { default: () => '同步' }))
        buttons.push(h(NButton, { size: 'small', onClick: () => handleDdl(row) }, { default: () => '建表SQL' }))
      }
      if (permission.can('dev:codegen:generate')) {
        buttons.push(h(NButton, { size: 'small', type: 'primary', onClick: () => openGenerate(row) }, { default: () => '生成' }))
      }
      if (permission.can('dev:codegen:remove')) {
        buttons.push(h(NButton, { size: 'small', type: 'error', onClick: () => handleDelete(row) }, { default: () => '删除' }))
      }
      return buttons.length ? h(NSpace, { class: 'table-actions', size: 'small' }, { default: () => buttons }) : '-'
    }
  }
]

const columnEditColumns: DataTableColumns<GenColumn> = [
  { title: '字段', key: 'columnName', width: 88, ellipsis: { tooltip: true } },
  {
    title: '描述',
    key: 'columnComment',
    width: 96,
    render: row => h(NInput, {
      size: 'small',
      style: { width: '88px' },
      value: row.columnComment,
      onUpdateValue: (v: string) => { row.columnComment = v }
    })
  },
  {
    title: 'Java类型',
    key: 'javaType',
    width: 92,
    render: row => renderCellSelect({
      value: row.javaType,
      selectOptions: javaTypeOptions,
      width: 84,
      onUpdateValue: (v) => { if (v) row.javaType = v }
    })
  },
  {
    title: '插入',
    key: 'isInsert',
    width: 48,
    align: 'center',
    render: row => renderBoolSwitch(row, 'isInsert')
  },
  {
    title: '必填',
    key: 'isRequired',
    width: 48,
    align: 'center',
    render: row => renderBoolSwitch(row, 'isRequired')
  },
  {
    title: '列表',
    key: 'isList',
    width: 48,
    align: 'center',
    render: row => renderBoolSwitch(row, 'isList')
  },
  {
    title: '表单',
    key: 'isEdit',
    width: 48,
    align: 'center',
    render: row => renderBoolSwitch(row, 'isEdit')
  },
  {
    title: '查询',
    key: 'isQuery',
    width: 48,
    align: 'center',
    render: row => renderBoolSwitch(row, 'isQuery')
  },
  {
    title: '查询方式',
    key: 'queryType',
    width: 80,
    render: row => renderCellSelect({
      value: row.queryType,
      selectOptions: queryTypeOptions,
      width: 72,
      onUpdateValue: (v) => { if (v) row.queryType = v }
    })
  },
  {
    title: '控件',
    key: 'htmlType',
    width: 92,
    render: row => renderCellSelect({
      value: row.htmlType,
      selectOptions: htmlTypeOptions,
      width: 84,
      onUpdateValue: (v) => {
        if (!v) return
        row.htmlType = v
        if (!['select', 'radio', 'checkbox'].includes(v)) row.dictType = undefined
      }
    })
  },
  {
    title: '字典类型',
    key: 'dictType',
    width: 128,
    ellipsis: { tooltip: true },
    render: row => {
      const isDictField = ['select', 'radio', 'checkbox'].includes(row.htmlType || '')
      if (!isDictField) return '-'
      return renderCellSelect({
        value: row.dictType ?? '',
        selectOptions: dictTypeOptions.value,
        width: 120,
        clearable: true,
        placeholder: '字典',
        onUpdateValue: (v) => { row.dictType = v || undefined }
      })
    }
  }
]

const activePreviewFile = computed(() => previewFiles.value.find(file => file.name === previewTab.value))

const activePreviewHtml = computed(() => {
  const file = activePreviewFile.value
  if (!file || !isMarkdownFile(file.name, file.language)) return ''
  return renderMarkdown(file.content)
})

function scrollPreviewTabs(direction: -1 | 1) {
  const el = previewTabsEl.value
  if (!el) return
  el.scrollBy({ left: direction * Math.max(160, el.clientWidth * 0.6), behavior: 'smooth' })
}

function isPreviewMarkdown(file: CodegenFile) {
  return isMarkdownFile(file.name, file.language)
}

async function loadData() {
  loading.value = true
  try {
    const res = await codegenApi.page({
      page: pagination.page,
      pageSize: pagination.pageSize,
      tableName: searchForm.tableName || undefined
    })
    tableData.value = res.records
    pagination.itemCount = res.total
  } finally {
    loading.value = false
  }
}

async function loadDbTables() {
  importLoading.value = true
  try {
    const res = await codegenApi.dbTables({
      page: importPagination.page,
      pageSize: importPagination.pageSize,
      tableName: importSearch.tableName || undefined
    })
    dbTables.value = res.records
    importPagination.itemCount = res.total
  } finally {
    importLoading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  void loadData()
}

function handleReset() {
  searchForm.tableName = ''
  pagination.page = 1
  void loadData()
}

function handleImportSearch() {
  importPagination.page = 1
  void loadDbTables()
}

function handleImportReset() {
  importSearch.tableName = ''
  importPagination.page = 1
  void loadDbTables()
}

function openImport() {
  showImportModal.value = true
  selectedTableNames.value = []
  importPagination.page = 1
  void loadDbTables()
}

async function handleImport() {
  if (!selectedTableNames.value.length) return
  const count = await codegenApi.import(selectedTableNames.value)
  message.success(`成功导入 ${count} 张表`)
  showImportModal.value = false
  await loadData()
}

async function loadDictTypes() {
  const types = await systemApi.dictTypes()
  dictTypeOptions.value = types.map(item => ({ label: `${item.name} (${item.code})`, value: item.code }))
}

async function openEdit(row: GenTable) {
  await loadDictTypes()
  editForm.value = JSON.parse(JSON.stringify(await codegenApi.get(row.id)))
  showEditModal.value = true
}

async function handleSaveEdit() {
  if (!editForm.value) return
  await codegenApi.update(editForm.value.id, editForm.value)
  message.success('配置已保存')
  showEditModal.value = false
  await loadData()
}

async function openPreview(row: GenTable) {
  resultChecklist.value = []
  const res = await codegenApi.preview(row.id)
  previewFiles.value = res.files
  previewTab.value = res.files[0]?.name ?? ''
  showPreviewModal.value = true
}

async function handleSync(row: GenTable) {
  await codegenApi.sync(row.id)
  message.success('字段已与数据库同步')
  await loadData()
}

async function handleDdl(row: GenTable) {
  const res = await codegenApi.ddl(row.id)
  const blob = new Blob([res.file.content], { type: 'text/sql;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = res.file.name
  link.click()
  URL.revokeObjectURL(url)
  message.success('建表 SQL 已下载')
}

function openGenerate(row: GenTable) {
  generateTarget.value = row
  generateMode.value = 'scaffold'
  showGenerateModal.value = true
}

async function confirmGenerate() {
  if (!generateTarget.value) return
  const id = generateTarget.value.id
  const res = await codegenApi.generate(id, generateMode.value)
  showGenerateModal.value = false

  const preview = await codegenApi.preview(id)
  previewFiles.value = preview.files
  previewTab.value = preview.files.find(file => file.name.endsWith('.java'))?.name
    ?? preview.files[0]?.name
    ?? ''
  showPreviewModal.value = true

  if (generateMode.value === 'download') {
    await downloadFiles([id])
    message.success('ZIP 已下载，可在预览中查看或复制源码')
  } else {
    resultChecklist.value = res.checklist
    message.success('代码已生成，请在预览中查看各文件')
  }
}

async function downloadFiles(ids: string[]) {
  const res = await codegenApi.downloadBatch(ids)
  const entries = res.files.map(file => ({ path: file.path, content: file.content }))
  const name = ids.length === 1
    ? `${res.files[0]?.path.split('/').pop()?.replace(/\.\w+$/, '') || 'codegen'}.zip`
    : `somirk-codegen-${Date.now()}.zip`
  downloadZip(entries, name)
  message.success('代码 ZIP 已下载')
}

async function handleBatchDownload() {
  if (!selectedIds.value.length) return
  await downloadFiles(selectedIds.value)
  if (selectedIds.value.length === 1) {
    const preview = await codegenApi.preview(selectedIds.value[0])
    previewFiles.value = preview.files
    previewTab.value = preview.files[0]?.name ?? ''
    showPreviewModal.value = true
  }
}

function handleDelete(row: GenTable) {
  dialog.warning({
    title: '删除配置',
    content: `确认删除表 ${row.tableName} 的生成配置？不会删除已复制到项目的代码。`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      await codegenApi.remove([row.id])
      message.success('已删除')
      await loadData()
    }
  })
}

function handleBatchDelete() {
  dialog.warning({
    title: '批量删除',
    content: `确认删除选中的 ${selectedIds.value.length} 项配置？`,
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      await codegenApi.remove(selectedIds.value)
      selectedIds.value = []
      message.success('已删除')
      await loadData()
    }
  })
}

async function copyCurrentFile() {
  const file = activePreviewFile.value
  if (!file) return
  await navigator.clipboard.writeText(file.content)
  message.success('已复制原始内容')
}

async function copyAllFiles() {
  if (!previewFiles.value.length) return
  const content = previewFiles.value.map(file => `// ===== ${file.path} =====\n${file.content}`).join('\n\n')
  await navigator.clipboard.writeText(content)
  message.success('全部源码已复制（原始格式）')
}

function downloadCurrentFile() {
  const file = activePreviewFile.value
  if (!file) return
  const blob = new Blob([file.content], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = file.name
  link.click()
  URL.revokeObjectURL(url)
  message.success('已下载原始文件')
}

onMounted(loadData)
</script>

<template>
  <div class="page-container">
    <NAlert type="info" class="gen-tip" :bordered="false">
      <template #icon><NIcon><CodeSlashOutline /></NIcon></template>
      标准流程：<strong>导入表</strong>（从数据库读取已有表结构）→ 配置字段 → <strong>生成代码</strong>（Entity / Vue 等）。
      若库中还没有表，可先点「建表SQL」下载 DDL 建表，再导入。
    </NAlert>

    <NCard class="page-layout" :bordered="false">
      <div class="search-form">
        <NForm inline :model="searchForm" label-placement="left">
          <NFormItem label="表名">
            <NInput v-model:value="searchForm.tableName" placeholder="请输入表名" clearable @keyup.enter="handleSearch" />
          </NFormItem>
          <NFormItem>
            <NSpace>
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

      <div class="table-toolbar">
        <NSpace>
          <NButton v-if="permission.can('dev:codegen:import')" type="primary" @click="openImport">
            <template #icon><NIcon><CloudDownloadOutline /></NIcon></template>
            导入表
          </NButton>
          <NButton
            v-if="permission.can('dev:codegen:generate')"
            type="success"
            :disabled="!selectedIds.length"
            @click="handleBatchDownload"
          >
            <template #icon><NIcon><CodeSlashOutline /></NIcon></template>
            生成代码
          </NButton>
          <NButton
            v-if="permission.can('dev:codegen:remove')"
            type="error"
            :disabled="!selectedIds.length"
            @click="handleBatchDelete"
          >
            <template #icon><NIcon><TrashOutline /></NIcon></template>
            删除
          </NButton>
        </NSpace>
      </div>

      <NDataTable
        :columns="columns"
        :data="tableData"
        :loading="loading"
        :row-key="(row: GenTable) => row.id"
        :scroll-x="1200"
        @update:checked-row-keys="keys => selectedIds = keys as string[]"
      />

      <div class="pagination-container">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50]"
          show-size-picker
          @update:page="loadData"
          @update:page-size="() => { pagination.page = 1; loadData() }"
        />
      </div>
    </NCard>

    <NModal v-model:show="showImportModal" preset="card" title="导入数据表" style="width: 900px">
      <div class="search-form">
        <NForm inline>
          <NFormItem label="表名">
            <NInput v-model:value="importSearch.tableName" placeholder="请输入表名" clearable @keyup.enter="handleImportSearch" />
          </NFormItem>
          <NFormItem>
            <NSpace>
              <NButton type="primary" @click="handleImportSearch">搜索</NButton>
              <NButton @click="handleImportReset">重置</NButton>
            </NSpace>
          </NFormItem>
        </NForm>
      </div>
      <NDataTable
        :loading="importLoading"
        :columns="[{ type: 'selection' }, { title: '表名', key: 'tableName' }, { title: '说明', key: 'tableComment' }, { title: '创建时间', key: 'createTime', width: 180 }]"
        :data="dbTables"
        :row-key="(row: DatabaseTable) => row.tableName"
        max-height="360"
        @update:checked-row-keys="keys => selectedTableNames = keys as string[]"
      />
      <div class="pagination-container">
        <NPagination
          v-model:page="importPagination.page"
          v-model:page-size="importPagination.pageSize"
          :item-count="importPagination.itemCount"
          :page-sizes="[10, 20, 50]"
          show-size-picker
          @update:page="loadDbTables"
          @update:page-size="() => { importPagination.page = 1; loadDbTables() }"
        />
      </div>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showImportModal = false">取消</NButton>
          <NButton type="primary" :disabled="!selectedTableNames.length" @click="handleImport">
            导入 ({{ selectedTableNames.length }})
          </NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="showEditModal" preset="card" title="编辑生成配置" class="gen-edit-modal" style="width: 1100px">
      <NTabs v-if="editForm" type="line">
        <NTabPane name="basic" tab="基本信息">
          <NForm :model="editForm" label-placement="left" label-width="96">
            <NGrid :cols="2" :x-gap="24">
              <NGi><NFormItem label="表名"><NInput v-model:value="editForm.tableName" disabled /></NFormItem></NGi>
              <NGi><NFormItem label="表描述"><NInput v-model:value="editForm.tableComment" /></NFormItem></NGi>
              <NGi><NFormItem label="实体类名"><NInput v-model:value="editForm.className" /></NFormItem></NGi>
              <NGi><NFormItem label="包路径"><NInput v-model:value="editForm.packageName" /></NFormItem></NGi>
              <NGi><NFormItem label="模块名"><NInput v-model:value="editForm.moduleName" /></NFormItem></NGi>
              <NGi><NFormItem label="业务名"><NInput v-model:value="editForm.businessName" /></NFormItem></NGi>
              <NGi><NFormItem label="功能名称"><NInput v-model:value="editForm.functionName" /></NFormItem></NGi>
              <NGi><NFormItem label="作者"><NInput v-model:value="editForm.author" /></NFormItem></NGi>
              <NGi :span="2">
                <NFormItem label="生成预设">
                  <NSelect v-model:value="editForm.preset" :options="presetOptions" />
                </NFormItem>
              </NGi>
              <NGi>
                <NFormItem label="生成模板">
                  <NSelect v-model:value="editForm.genType" :options="genTypeOptions" />
                </NFormItem>
              </NGi>
              <NGi>
                <NFormItem label="上级菜单">
                  <NSelect v-model:value="editForm.parentMenuId" :options="parentMenuOptions" clearable />
                </NFormItem>
              </NGi>
              <NGi>
                <NFormItem label="生成路径">
                  <NInput v-model:value="editForm.genPath" placeholder="/" />
                </NFormItem>
              </NGi>
              <NGi :span="2">
                <NFormItem label="备注">
                  <NInput v-model:value="editForm.remark" type="textarea" :rows="2" placeholder="可选备注" />
                </NFormItem>
              </NGi>
            </NGrid>
          </NForm>
        </NTabPane>
        <NTabPane name="columns" tab="字段配置">
          <NDataTable
            class="data-table-framed field-config-table"
            :columns="columnEditColumns"
            :data="editForm.columns"
            :max-height="420"
            size="small"
          />
        </NTabPane>
        <NTabPane name="layout" tab="布局配置">
          <NForm :model="editForm" label-placement="left" label-width="120">
            <NFormItem label="表单布局">
              <NRadioGroup v-model:value="editForm.formLayout">
                <NSpace>
                  <NRadio value="vertical">从上到下（单列）</NRadio>
                  <NRadio value="grid">一行两列</NRadio>
                </NSpace>
              </NRadioGroup>
            </NFormItem>
          </NForm>
          <NAlert type="info">个人项目推荐「一行两列」，弹窗更紧凑；字段少时可用单列。</NAlert>
        </NTabPane>
      </NTabs>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showEditModal = false">取消</NButton>
          <NButton type="primary" @click="handleSaveEdit">保存</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="showPreviewModal" preset="card" title="代码预览" style="width: 92vw; max-width: 1200px" class="preview-modal">
      <NAlert v-if="resultChecklist.length" type="info" class="preview-checklist" :bordered="false">
        <NSteps vertical size="small">
          <NStep v-for="item in resultChecklist" :key="item.step" :title="item.title" :description="item.detail" />
        </NSteps>
      </NAlert>
      <div class="preview-toolbar">
        <NSpace>
          <NButton size="small" @click="copyCurrentFile">
            <template #icon><NIcon><CopyOutline /></NIcon></template>
            复制源码
          </NButton>
          <NButton size="small" @click="downloadCurrentFile">
            <template #icon><NIcon><DownloadOutline /></NIcon></template>
            下载文件
          </NButton>
          <NButton size="small" @click="copyAllFiles">
            <template #icon><NIcon><CopyOutline /></NIcon></template>
            复制全部
          </NButton>
        </NSpace>
      </div>
      <div class="preview-file-bar">
        <NButton quaternary circle size="small" title="向左" @click="scrollPreviewTabs(-1)">
          <template #icon><NIcon><ChevronBackOutline /></NIcon></template>
        </NButton>
        <div ref="previewTabsEl" class="preview-file-scroll">
          <button
            v-for="file in previewFiles"
            :key="file.name"
            type="button"
            class="preview-file-chip"
            :class="{ active: previewTab === file.name }"
            @click="previewTab = file.name"
          >
            {{ file.name }}
          </button>
        </div>
        <NButton quaternary circle size="small" title="向右" @click="scrollPreviewTabs(1)">
          <template #icon><NIcon><ChevronForwardOutline /></NIcon></template>
        </NButton>
      </div>
      <div v-if="activePreviewFile" class="preview-pane">
        <div class="preview-path">{{ activePreviewFile.path }}</div>
        <div
          v-if="isPreviewMarkdown(activePreviewFile)"
          class="markdown-preview"
          v-html="activePreviewHtml"
        />
        <NCode
          v-else
          :code="activePreviewFile.content"
          :language="activePreviewFile.language || languageFromFileName(activePreviewFile.name)"
          word-wrap
          show-line-numbers
        />
      </div>
    </NModal>

    <NModal v-model:show="showGenerateModal" preset="card" title="生成代码" style="width: 520px">
      <NAlert type="info" style="margin-bottom: 16px">
        选择适合个人开发者的输出方式
      </NAlert>
      <NRadioGroup v-model:value="generateMode">
        <NSpace vertical size="large" style="width: 100%">
          <NCard
            class="generate-option"
            :class="{ active: generateMode === 'scaffold' }"
            hoverable
            @click="generateMode = 'scaffold'"
          >
            <div class="generate-option-title">
              <NIcon size="20" color="#18a058"><SettingsOutline /></NIcon>
              <span>脚手架清单（推荐）</span>
            </div>
            <p>生成落地步骤 + 文件路径清单，适合手动复制到 monorepo，可控且安全。</p>
          </NCard>
          <NCard
            class="generate-option"
            :class="{ active: generateMode === 'download' }"
            hoverable
            @click="generateMode = 'download'"
          >
            <div class="generate-option-title">
              <NIcon size="20" color="#2080f0"><DownloadOutline /></NIcon>
              <span>下载 ZIP 代码包</span>
            </div>
            <p>将所有生成文件打包为 ZIP，包含后端、前端 API 与管理页面。</p>
          </NCard>
        </NSpace>
      </NRadioGroup>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showGenerateModal = false">取消</NButton>
          <NButton type="primary" @click="confirmGenerate">开始生成</NButton>
        </NSpace>
      </template>
    </NModal>
  </div>
</template>

<style scoped>
.gen-tip {
  margin-bottom: 16px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.preview-toolbar {
  margin-bottom: 12px;
}

.preview-checklist {
  margin-bottom: 12px;
}

.preview-file-bar {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-bottom: 12px;
}

.preview-file-scroll {
  flex: 1;
  display: flex;
  gap: 8px;
  overflow-x: auto;
  scroll-behavior: smooth;
  padding: 4px 2px;
  scrollbar-width: thin;
}

.preview-file-scroll::-webkit-scrollbar {
  height: 6px;
}

.preview-file-scroll::-webkit-scrollbar-thumb {
  background: #d1d5db;
  border-radius: 999px;
}

.preview-file-chip {
  flex: 0 0 auto;
  max-width: 220px;
  padding: 6px 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
  color: #4b5563;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
}

.preview-file-chip:hover {
  border-color: #9ca3af;
}

.preview-file-chip.active {
  border-color: #111827;
  background: #111827;
  color: #fff;
}

.preview-path {
  margin-bottom: 8px;
  font-size: 12px;
  color: #6b7280;
}

.preview-pane :deep(.n-code) {
  max-height: 62vh;
  overflow: auto;
}

.markdown-preview {
  max-height: 62vh;
  overflow: auto;
  padding: 16px 20px;
  border-radius: 8px;
  background: #fafafa;
  line-height: 1.7;
  color: #1f2937;
}

.markdown-preview :deep(h1) {
  font-size: 22px;
  margin: 0 0 12px;
}

.markdown-preview :deep(h2) {
  font-size: 18px;
  margin: 20px 0 10px;
}

.markdown-preview :deep(h3) {
  font-size: 16px;
  margin: 16px 0 8px;
}

.markdown-preview :deep(p),
.markdown-preview :deep(li) {
  margin: 6px 0;
}

.markdown-preview :deep(ul),
.markdown-preview :deep(ol) {
  padding-left: 1.4em;
}

.markdown-preview :deep(code) {
  padding: 2px 6px;
  border-radius: 4px;
  background: #eef2f7;
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-size: 0.92em;
}

.markdown-preview :deep(pre) {
  padding: 12px;
  border-radius: 8px;
  background: #111827;
  color: #f9fafb;
  overflow: auto;
}

.markdown-preview :deep(pre code) {
  padding: 0;
  background: transparent;
  color: inherit;
}

body.dark-theme .markdown-preview {
  background: #18181c;
  color: #ffffffd1;
}

body.dark-theme .markdown-preview :deep(code) {
  background: #27272a;
}

.generate-option {
  cursor: pointer;
  border: 1px solid transparent;
}

.generate-option.active {
  border-color: #18a058;
  background: rgba(24, 160, 88, 0.06);
}

.generate-option-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  margin-bottom: 8px;
}

.generate-option p {
  margin: 0;
  font-size: 13px;
  color: #6b7280;
  line-height: 1.6;
}

body.dark-theme .generate-option p {
  color: #a1a1aa;
}

:deep(.field-config-table .n-data-table-th),
:deep(.field-config-table .n-data-table-td) {
  padding: 8px 6px;
}

:deep(.field-config-table .n-data-table-th) {
  font-size: 12px;
  white-space: nowrap;
}

:deep(.field-config-table .n-base-selection-label) {
  font-size: 12px;
}

:deep(.field-config-table .n-input__input-el) {
  font-size: 12px;
}
</style>
