<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NCode,
  NDataTable,
  NDescriptions,
  NDescriptionsItem,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NPagination,
  NSelect,
  NSpace,
  NTag,
  NText,
  NTooltip,
  useDialog,
  useMessage,
  type DataTableColumns
} from 'naive-ui'
import { RefreshOutline, SearchOutline, TrashOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { monitorApi, type OperLogItem } from '@/api/monitor'
import { usePermissionStore } from '@/stores/permission'
import { shortId } from '@/utils/id'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const searchForm = reactive({ title: '', operName: '', status: null as number | null })
const statusOptions = [
  { label: '正常', value: 0 },
  { label: '异常', value: 1 }
]
const businessTypeMap: Record<number, string> = {
  0: '其他', 1: '新增', 2: '修改', 3: '删除', 4: '查询', 5: '导出'
}

const loading = ref(false)
const tableData = ref<OperLogItem[]>([])
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })
const detailVisible = ref(false)
const detailData = ref<OperLogItem | null>(null)

const columns: DataTableColumns<OperLogItem> = [
  {
    title: 'ID',
    key: 'id',
    width: 88,
    render: row =>
      h(NTooltip, null, {
        trigger: () => h('span', { class: 'mono-id' }, shortId(row.id)),
        default: () => row.id
      })
  },
  { title: '模块名称', key: 'title', width: 120 },
  { title: '业务类型', key: 'businessType', width: 90, render: row => businessTypeMap[row.businessType] ?? '其他' },
  { title: '请求方式', key: 'requestMethod', width: 90 },
  { title: '操作人员', key: 'operName', width: 100 },
  { title: 'IP地址', key: 'operIp', width: 130 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: row => h(NTag, { size: 'small', type: row.status === 0 ? 'success' : 'error' }, { default: () => (row.status === 0 ? '正常' : '异常') })
  },
  { title: '耗时', key: 'costTime', width: 90, render: row => `${row.costTime}ms` },
  { title: '操作时间', key: 'operTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 140,
    render: row => h(NSpace, null, {
      default: () => [
        h(NButton, { size: 'small', onClick: () => openDetail(row) }, { default: () => '详情' }),
        permission.can('system:operlog:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

async function load() {
  loading.value = true
  try {
    const result = await monitorApi.operLogs({
      page: pagination.page,
      pageSize: pagination.pageSize,
      title: searchForm.title,
      operName: searchForm.operName,
      status: searchForm.status
    })
    tableData.value = result.records
    pagination.itemCount = result.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  void load()
}

function handleReset() {
  searchForm.title = ''
  searchForm.operName = ''
  searchForm.status = null
  handleSearch()
}

function openDetail(row: OperLogItem) {
  detailData.value = row
  detailVisible.value = true
}

async function remove(id: string) {
  await monitorApi.deleteOperLog(id)
  message.success('日志已删除')
  await load()
}

function handleClean() {
  dialog.warning({
    title: '清空日志',
    content: '确定清空全部操作日志吗？',
    positiveText: '清空',
    negativeText: '取消',
    onPositiveClick: async () => {
      await monitorApi.cleanOperLogs()
      message.success('日志已清空')
      await load()
    }
  })
}

onMounted(load)
</script>

<template>
  <PageShell title="操作日志" subtitle="记录后台管理操作行为，支持检索、详情与清理。">
    <NCard :bordered="false" class="page-card">
      <div class="search-form">
        <NForm inline label-placement="left">
          <NFormItem label="模块名称"><NInput v-model:value="searchForm.title" clearable placeholder="请输入模块名称" /></NFormItem>
          <NFormItem label="操作人员"><NInput v-model:value="searchForm.operName" clearable placeholder="请输入操作人员" /></NFormItem>
          <NFormItem label="状态"><NSelect v-model:value="searchForm.status" clearable :options="statusOptions" style="width: 120px" /></NFormItem>
          <NFormItem>
            <NSpace>
              <NButton type="primary" @click="handleSearch"><template #icon><NIcon><SearchOutline /></NIcon></template>搜索</NButton>
              <NButton @click="handleReset"><template #icon><NIcon><RefreshOutline /></NIcon></template>重置</NButton>
            </NSpace>
          </NFormItem>
        </NForm>
      </div>

      <div class="table-toolbar">
        <NButton v-if="permission.can('system:operlog:delete')" type="error" @click="handleClean">
          <template #icon><NIcon><TrashOutline /></NIcon></template>
          清空日志
        </NButton>
      </div>

      <NDataTable :columns="columns" :data="tableData" :loading="loading" :scroll-x="1200" />
      <div class="pagination-bar">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50]"
          show-size-picker
          @update:page="load"
          @update:page-size="() => { pagination.page = 1; load() }"
        />
      </div>
    </NCard>

    <NModal v-model:show="detailVisible" preset="card" title="日志详情" style="width: 760px">
      <NDescriptions v-if="detailData" :column="2" label-placement="left">
        <NDescriptionsItem label="模块名称">{{ detailData.title }}</NDescriptionsItem>
        <NDescriptionsItem label="请求方式">{{ detailData.requestMethod }}</NDescriptionsItem>
        <NDescriptionsItem label="操作人员">{{ detailData.operName }}</NDescriptionsItem>
        <NDescriptionsItem label="操作地址">{{ detailData.operIp }}</NDescriptionsItem>
        <NDescriptionsItem label="请求地址" :span="2">{{ detailData.operUrl }}</NDescriptionsItem>
        <NDescriptionsItem label="方法名称" :span="2">{{ detailData.method }}</NDescriptionsItem>
        <NDescriptionsItem label="请求参数" :span="2">
          <div class="code-block"><NCode :code="detailData.operParam" language="json" word-wrap /></div>
        </NDescriptionsItem>
        <NDescriptionsItem label="返回参数" :span="2">
          <div class="code-block"><NCode :code="detailData.jsonResult" language="json" word-wrap /></div>
        </NDescriptionsItem>
        <NDescriptionsItem label="操作状态">
          <NTag :type="detailData.status === 0 ? 'success' : 'error'" size="small">{{ detailData.status === 0 ? '正常' : '异常' }}</NTag>
        </NDescriptionsItem>
        <NDescriptionsItem label="耗时">{{ detailData.costTime }}ms</NDescriptionsItem>
        <NDescriptionsItem label="操作时间" :span="2">{{ detailData.operTime }}</NDescriptionsItem>
        <NDescriptionsItem v-if="detailData.errorMsg" label="错误信息" :span="2">
          <NText type="error">{{ detailData.errorMsg }}</NText>
        </NDescriptionsItem>
      </NDescriptions>
    </NModal>
  </PageShell>
</template>
