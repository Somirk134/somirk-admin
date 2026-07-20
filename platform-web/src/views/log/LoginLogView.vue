<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NPagination,
  NSelect,
  NSpace,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
  type DataTableColumns
} from 'naive-ui'
import { RefreshOutline, SearchOutline, TrashOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { monitorApi, type LoginLogItem } from '@/api/monitor'
import { usePermissionStore } from '@/stores/permission'
import { shortId } from '@/utils/id'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const searchForm = reactive({ username: '', status: null as number | null })
const statusOptions = [
  { label: '成功', value: 0 },
  { label: '失败', value: 1 }
]

const loading = ref(false)
const tableData = ref<LoginLogItem[]>([])
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const columns: DataTableColumns<LoginLogItem> = [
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
  { title: '用户名', key: 'username', width: 120 },
  { title: 'IP地址', key: 'operIp', width: 130 },
  { title: '登录地点', key: 'loginLocation', width: 120 },
  { title: '浏览器', key: 'browser', width: 120 },
  { title: '操作系统', key: 'os', width: 120 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: row => h(NTag, { size: 'small', type: row.status === 0 ? 'success' : 'error' }, { default: () => (row.status === 0 ? '成功' : '失败') })
  },
  { title: '提示信息', key: 'msg', ellipsis: { tooltip: true } },
  { title: '登录时间', key: 'loginTime', width: 170 },
  {
    title: '操作',
    key: 'actions',
    width: 90,
    render: row => permission.can('system:loginlog:delete')
      ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' })
      : null
  }
]

async function load() {
  loading.value = true
  try {
    const result = await monitorApi.loginLogs({
      page: pagination.page,
      pageSize: pagination.pageSize,
      username: searchForm.username,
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
  searchForm.username = ''
  searchForm.status = null
  handleSearch()
}

async function remove(id: string) {
  await monitorApi.deleteLoginLog(id)
  message.success('日志已删除')
  await load()
}

function handleClean() {
  dialog.warning({
    title: '清空日志',
    content: '确定清空全部登录日志吗？',
    positiveText: '清空',
    negativeText: '取消',
    onPositiveClick: async () => {
      await monitorApi.cleanLoginLogs()
      message.success('日志已清空')
      await load()
    }
  })
}

onMounted(load)
</script>

<template>
  <PageShell title="登录日志" subtitle="记录登录成功与失败事件，支持筛选与清理。">
    <NCard :bordered="false" class="page-card">
      <div class="search-form">
        <NForm inline label-placement="left">
          <NFormItem label="用户名"><NInput v-model:value="searchForm.username" clearable placeholder="请输入用户名" /></NFormItem>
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
        <NButton v-if="permission.can('system:loginlog:delete')" type="error" @click="handleClean">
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
  </PageShell>
</template>
