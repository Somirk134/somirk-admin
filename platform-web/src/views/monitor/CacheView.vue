<script setup lang="ts">
import { computed, h, onMounted, onUnmounted, ref } from 'vue'
import {
  NButton,
  NCard,
  NCode,
  NDataTable,
  NDescriptions,
  NDescriptionsItem,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NIcon,
  NInput,
  NModal,
  NScrollbar,
  NSpace,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns
} from 'naive-ui'
import { EyeOutline, SearchOutline, TrashOutline } from '@vicons/ionicons5'
import { monitorApi } from '@/api/monitor'

const message = useMessage()
const dialog = useDialog()

const keys = ref<string[]>([])
const keyRows = computed(() => keys.value.map(key => ({ key })))
const keysLoading = ref(false)
const searchPattern = ref('*')

const detailVisible = ref(false)
const cacheDetail = ref({ key: '', type: '', value: '', ttl: -1 })

const columns: DataTableColumns<{ key: string }> = [
  { title: '键名', key: 'key', render: row => h('span', { style: 'word-break: break-all;' }, row.key) },
  {
    title: '操作',
    key: 'actions',
    width: 180,
    render: row => h(NSpace, null, {
      default: () => [
        h(NButton, { size: 'small', quaternary: true, type: 'primary', onClick: () => handleView(row.key) }, {
          default: () => [h(NIcon, null, { default: () => h(EyeOutline) }), ' 查看']
        }),
        h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row.key) }, {
          default: () => [h(NIcon, null, { default: () => h(TrashOutline) }), ' 删除']
        })
      ]
    })
  }
]

const memoryChartRef = ref<HTMLElement | null>(null)
const qpsChartRef = ref<HTMLElement | null>(null)
const hitRateChartRef = ref<HTMLElement | null>(null)
const clientsChartRef = ref<HTMLElement | null>(null)
let memoryChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let qpsChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let hitRateChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let clientsChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null

const timeLabels: string[] = []
const qpsData: number[] = []
const hitRateData: number[] = []
const clientsData: number[] = []
const MAX_POINTS = 20

let timer: ReturnType<typeof setInterval> | null = null

async function loadStats() {
  try {
    const stats = await monitorApi.cacheStats()
    updateCharts(stats)
  } catch { /* ignore */ }
}

function updateCharts(stats: { usedMemory: number; maxMemory: number; ops: number; hitRate: number; connectedClients: number }) {
  const now = new Date().toLocaleTimeString()
  timeLabels.push(now)
  if (timeLabels.length > MAX_POINTS) timeLabels.shift()

  qpsData.push(stats.ops)
  if (qpsData.length > MAX_POINTS) qpsData.shift()

  hitRateData.push(Math.round(stats.hitRate * 100))
  if (hitRateData.length > MAX_POINTS) hitRateData.shift()

  clientsData.push(stats.connectedClients)
  if (clientsData.length > MAX_POINTS) clientsData.shift()

  import('echarts').then(echarts => {
    if (!memoryChartRef.value) return
    if (!memoryChart) memoryChart = echarts.init(memoryChartRef.value)
    const used = stats.usedMemory
    const max = stats.maxMemory || used || 1
    const usedPercent = max > 0 ? Math.min((used / max) * 100, 100) : 0
    memoryChart.setOption({
      tooltip: { formatter: '{b}: {c}%' },
      series: [{
        type: 'pie',
        radius: ['50%', '75%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: false,
        label: { show: true, formatter: () => `已用 ${usedPercent.toFixed(1)}%` },
        data: [
          { value: usedPercent, name: '已用', itemStyle: { color: '#18a058' } },
          { value: 100 - usedPercent, name: '可用', itemStyle: { color: '#e5e7eb' } }
        ]
      }]
    })

    if (!qpsChart && qpsChartRef.value) qpsChart = echarts.init(qpsChartRef.value)
    qpsChart?.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: timeLabels },
      yAxis: { type: 'value', name: 'QPS' },
      series: [{ data: qpsData, type: 'line', smooth: true, areaStyle: {}, itemStyle: { color: '#18a058' } }]
    })

    if (!hitRateChart && hitRateChartRef.value) hitRateChart = echarts.init(hitRateChartRef.value)
    hitRateChart?.setOption({
      tooltip: { trigger: 'axis', formatter: '{b}: {c}%' },
      xAxis: { type: 'category', data: timeLabels },
      yAxis: { type: 'value', name: '命中率%', min: 0, max: 100 },
      series: [{ data: hitRateData, type: 'line', smooth: true, areaStyle: {}, itemStyle: { color: '#2080f0' } }]
    })

    if (!clientsChart && clientsChartRef.value) clientsChart = echarts.init(clientsChartRef.value)
    clientsChart?.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: timeLabels },
      yAxis: { type: 'value', name: '连接数' },
      series: [{ data: clientsData, type: 'line', smooth: true, areaStyle: {}, itemStyle: { color: '#f0a020' } }]
    })
  }).catch(() => {})
}

async function loadKeys() {
  keysLoading.value = true
  try {
    keys.value = await monitorApi.cacheKeys(searchPattern.value) || []
  } finally {
    keysLoading.value = false
  }
}

async function handleView(key: string) {
  detailVisible.value = true
  try {
    const res = await monitorApi.cacheValue(key)
    cacheDetail.value = { key, type: res.type || 'unknown', value: res.value, ttl: res.ttl ?? -1 }
  } catch {
    message.error('获取详情失败')
    detailVisible.value = false
  }
}

function handleDelete(key: string) {
  dialog.warning({
    title: '提示',
    content: `确定要删除缓存"${key}"吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await monitorApi.deleteCache(key)
      message.success('删除成功')
      keys.value = keys.value.filter(item => item !== key)
    }
  })
}

function formatTTL(ttl: number) {
  if (ttl === -1) return '永久有效'
  if (ttl === -2) return '已过期'
  return `${ttl} 秒`
}

function formatValue(value: unknown) {
  if (!value) return ''
  if (typeof value === 'string') {
    try { return JSON.stringify(JSON.parse(value), null, 2) } catch { return value }
  }
  return JSON.stringify(value, null, 2)
}

onMounted(() => {
  loadKeys()
  loadStats()
  timer = setInterval(loadStats, 3000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  memoryChart?.dispose()
  qpsChart?.dispose()
  hitRateChart?.dispose()
  clientsChart?.dispose()
})
</script>

<template>
  <div class="page-container">
    <div class="stats-section">
      <NGrid :cols="2" :x-gap="16" :y-gap="16">
        <NGi>
          <NCard title="内存使用" size="small" class="monitor-chart-card">
            <div ref="memoryChartRef" class="chart-box" />
          </NCard>
        </NGi>
        <NGi>
          <NCard title="QPS 折线图" size="small" class="monitor-chart-card">
            <div ref="qpsChartRef" class="chart-box" />
          </NCard>
        </NGi>
        <NGi>
          <NCard title="命中率趋势" size="small" class="monitor-chart-card">
            <div ref="hitRateChartRef" class="chart-box" />
          </NCard>
        </NGi>
        <NGi>
          <NCard title="连接数趋势" size="small" class="monitor-chart-card">
            <div ref="clientsChartRef" class="chart-box" />
          </NCard>
        </NGi>
      </NGrid>
    </div>

    <NCard title="缓存键列表" class="monitor-page-card" style="margin-top: 16px">
      <div class="search-form">
        <NForm inline label-placement="left">
          <NFormItem label="键名模式">
            <NInput v-model:value="searchPattern" placeholder="请输入键名模式" clearable style="width: 300px" />
          </NFormItem>
          <NFormItem>
            <NButton type="primary" @click="loadKeys">
              <template #icon><NIcon><SearchOutline /></NIcon></template>
              搜索
            </NButton>
          </NFormItem>
        </NForm>
      </div>
      <NDataTable :columns="columns" :data="keyRows" :loading="keysLoading" :row-key="(row: { key: string }) => row.key" />
    </NCard>

    <NModal v-model:show="detailVisible" preset="card" title="缓存详情" style="width: 800px">
      <NDescriptions :column="1" label-placement="left" bordered>
        <NDescriptionsItem label="键名">{{ cacheDetail.key }}</NDescriptionsItem>
        <NDescriptionsItem label="类型">
          <NTag type="info">{{ cacheDetail.type }}</NTag>
        </NDescriptionsItem>
        <NDescriptionsItem label="有效期">{{ formatTTL(cacheDetail.ttl) }}</NDescriptionsItem>
        <NDescriptionsItem label="值">
          <NScrollbar style="max-height: 400px">
            <NCode :code="formatValue(cacheDetail.value)" language="json" word-wrap />
          </NScrollbar>
        </NDescriptionsItem>
      </NDescriptions>
    </NModal>
  </div>
</template>
