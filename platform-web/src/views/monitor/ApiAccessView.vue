<script setup lang="ts">
import { computed, h, onMounted, onUnmounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NDatePicker,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NIcon,
  NInput,
  NPagination,
  NSelect,
  NSpace,
  NTooltip,
  type DataTableColumns
} from 'naive-ui'
import { RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import { monitorApi, type ApiAccessLog, type ApiAccessStatistics } from '@/api/monitor'
import { shortId } from '@/utils/id'

const stats = reactive<ApiAccessStatistics>({
  totalCount: 0,
  successCount: 0,
  failCount: 0,
  dailyStats: {},
  topPaths: [],
  methodCount: {}
})

const methodChartRef = ref<HTMLElement | null>(null)
const pathChartRef = ref<HTMLElement | null>(null)
const lineChartRef = ref<HTMLElement | null>(null)
let methodChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let pathChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let lineChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null

const searchForm = reactive({
  apiPath: '',
  method: null as string | null,
  success: null as number | null
})

const dateRange = ref<[number, number] | null>(null)
const tableData = ref<ApiAccessLog[]>([])
const loading = ref(false)
const pagination = reactive({ page: 1, pageSize: 20, itemCount: 0 })

const methodOptions = [
  { label: 'GET', value: 'GET' },
  { label: 'POST', value: 'POST' },
  { label: 'PUT', value: 'PUT' },
  { label: 'DELETE', value: 'DELETE' }
]

const successOptions = [
  { label: '成功', value: 1 },
  { label: '失败', value: 0 }
]

const columns: DataTableColumns<ApiAccessLog> = [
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
  { title: 'API 路径', key: 'apiPath', ellipsis: { tooltip: true }, minWidth: 200 },
  { title: '方法', key: 'method', width: 80 },
  { title: '状态码', key: 'statusCode', width: 90 },
  { title: '成功', key: 'success', width: 70, render: row => (row.success === 1 ? '是' : '否') },
  { title: '耗时(ms)', key: 'costTime', width: 90 },
  { title: 'IP', key: 'ip', width: 140, ellipsis: { tooltip: true } },
  {
    title: '用户ID',
    key: 'userId',
    width: 100,
    ellipsis: { tooltip: true },
    render: row =>
      row.userId
        ? h(NTooltip, null, {
            trigger: () => h('span', { class: 'mono-id' }, shortId(row.userId)),
            default: () => String(row.userId)
          })
        : '-'
  },
  { title: '请求时间', key: 'startTime', width: 170, ellipsis: { tooltip: true } }
]

const startDate = computed(() => {
  const d = new Date()
  d.setDate(d.getDate() - 6)
  return d.toISOString().slice(0, 10)
})
const endDate = computed(() => new Date().toISOString().slice(0, 10))

async function loadStatistics() {
  try {
    const res = await monitorApi.apiAccessStatistics({ startDate: startDate.value, endDate: endDate.value })
    Object.assign(stats, res)
    updateCharts()
  } catch { /* ignore */ }
}

function updateCharts() {
  import('echarts').then(echarts => {
    if (methodChartRef.value && stats.methodCount) {
      if (!methodChart) methodChart = echarts.init(methodChartRef.value)
      const data = Object.entries(stats.methodCount).map(([name, value]) => ({ name, value }))
      methodChart.setOption({
        tooltip: { trigger: 'item' },
        series: [{ type: 'pie', radius: '60%', data }]
      })
    }
    if (pathChartRef.value && stats.topPaths?.length) {
      if (!pathChart) pathChart = echarts.init(pathChartRef.value)
      const xData = stats.topPaths.map(p => (p.apiPath.length > 25 ? `${p.apiPath.slice(0, 22)}...` : p.apiPath))
      const yData = stats.topPaths.map(p => p.count)
      pathChart.setOption({
        tooltip: { trigger: 'axis' },
        grid: { left: 80, right: 20, bottom: 60 },
        xAxis: { type: 'category', data: xData, axisLabel: { rotate: 30 } },
        yAxis: { type: 'value' },
        series: [{ type: 'bar', data: yData, itemStyle: { color: '#18a058' } }]
      })
    }
    if (lineChartRef.value && stats.dailyStats) {
      if (!lineChart) lineChart = echarts.init(lineChartRef.value)
      const keys = Object.keys(stats.dailyStats).sort()
      const totalData = keys.map(k => stats.dailyStats[k]?.total ?? 0)
      const successData = keys.map(k => stats.dailyStats[k]?.success ?? 0)
      const failData = keys.map(k => stats.dailyStats[k]?.fail ?? 0)
      lineChart.setOption({
        tooltip: { trigger: 'axis' },
        legend: { data: ['总数', '成功', '失败'] },
        xAxis: { type: 'category', data: keys },
        yAxis: { type: 'value' },
        series: [
          { name: '总数', type: 'line', smooth: true, data: totalData, itemStyle: { color: '#18a058' } },
          { name: '成功', type: 'line', smooth: true, data: successData, itemStyle: { color: '#2080f0' } },
          { name: '失败', type: 'line', smooth: true, data: failData, itemStyle: { color: '#d03050' } }
        ]
      })
    }
  }).catch(() => {})
}

async function loadPage() {
  loading.value = true
  try {
    const formatDt = (ms: number) => {
      const d = new Date(ms)
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
    }
    const [startTime, endTime] = dateRange.value
      ? [formatDt(dateRange.value[0]), formatDt(dateRange.value[1])]
      : [undefined, undefined]
    const res = await monitorApi.apiAccessPage({
      page: pagination.page,
      pageSize: pagination.pageSize,
      apiPath: searchForm.apiPath || undefined,
      method: searchForm.method || undefined,
      success: searchForm.success,
      startTime,
      endTime
    })
    tableData.value = res.records
    pagination.itemCount = res.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  loadPage()
}

function handleReset() {
  searchForm.apiPath = ''
  searchForm.method = null
  searchForm.success = null
  dateRange.value = null
  pagination.page = 1
  loadPage()
}

let timer: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  loadStatistics()
  loadPage()
  timer = setInterval(loadStatistics, 10000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  methodChart?.dispose()
  pathChart?.dispose()
  lineChart?.dispose()
})
</script>

<template>
  <div class="page-container">
    <NCard class="page-layout monitor-page-card">
      <div class="stats-section">
        <div class="stats-cards">
          <NCard class="monitor-stat-card" size="small" :bordered="false">
            <div class="stat-item">
              <span class="stat-value">{{ stats.totalCount }}</span>
              <span class="stat-label">请求总数</span>
            </div>
          </NCard>
          <NCard class="monitor-stat-card success" size="small" :bordered="false">
            <div class="stat-item">
              <span class="stat-value">{{ stats.successCount }}</span>
              <span class="stat-label">成功</span>
            </div>
          </NCard>
          <NCard class="monitor-stat-card fail" size="small" :bordered="false">
            <div class="stat-item">
              <span class="stat-value">{{ stats.failCount }}</span>
              <span class="stat-label">失败</span>
            </div>
          </NCard>
        </div>

        <NGrid :cols="2" :x-gap="16" class="stats-charts">
          <NGi>
            <NCard title="请求方法分布" size="small" class="monitor-chart-card">
              <div ref="methodChartRef" class="chart-box" />
            </NCard>
          </NGi>
          <NGi>
            <NCard title="Top10 API 路径" size="small" class="monitor-chart-card">
              <div ref="pathChartRef" class="chart-box" />
            </NCard>
          </NGi>
          <NGi :span="2">
            <NCard title="每日请求趋势" size="small" class="monitor-chart-card">
              <div ref="lineChartRef" class="chart-box" />
            </NCard>
          </NGi>
        </NGrid>
      </div>

      <div class="search-form">
        <NForm inline :model="searchForm" label-placement="left">
          <NFormItem label="API 路径">
            <NInput v-model:value="searchForm.apiPath" placeholder="请输入路径" clearable style="width: 200px" />
          </NFormItem>
          <NFormItem label="请求方法">
            <NSelect v-model:value="searchForm.method" placeholder="请选择" :options="methodOptions" clearable style="width: 120px" />
          </NFormItem>
          <NFormItem label="状态">
            <NSelect v-model:value="searchForm.success" placeholder="请选择" :options="successOptions" clearable style="width: 100px" />
          </NFormItem>
          <NFormItem label="日期范围">
            <NDatePicker v-model:value="dateRange" type="datetimerange" clearable />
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

      <NDataTable :columns="columns" :data="tableData" :loading="loading" :row-key="(row: ApiAccessLog) => row.id!" :scroll-x="1100" />

      <div class="pagination-bar">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50, 100]"
          show-size-picker
          show-quick-jumper
          @update:page="loadPage"
          @update:page-size="loadPage"
        >
          <template #prefix>共 {{ pagination.itemCount }} 条</template>
        </NPagination>
      </div>
    </NCard>
  </div>
</template>
