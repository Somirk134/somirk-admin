<script setup lang="ts">
import { h, onMounted, onUnmounted, ref } from 'vue'
import { NCard, NDataTable, NDescriptions, NDescriptionsItem, NGi, NGrid, NProgress, type DataTableColumns } from 'naive-ui'
import { monitorApi, type ServerDiskInfo, type ServerInfo } from '@/api/monitor'

const serverInfo = ref<ServerInfo>({
  cpu: { name: '-', arch: '-', availableProcessors: 0, systemLoadAverage: 0 },
  memory: { heapInit: '-', heapUsed: '-', heapMax: '-', nonHeapUsed: '-' },
  jvm: { name: '-', version: '-', startTime: '-', uptime: '-' },
  sys: { hostName: '-', hostAddress: '-', osName: '-', osVersion: '-' },
  disks: []
})

const cpuChartRef = ref<HTMLElement | null>(null)
const memoryChartRef = ref<HTMLElement | null>(null)

let timer: ReturnType<typeof setInterval> | null = null
let cpuChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let memoryChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
const cpuData: number[] = []
const memoryData: number[] = []
const timeLabels: string[] = []

const diskColumns: DataTableColumns<ServerDiskInfo> = [
  { title: '盘符路径', key: 'path', width: 100 },
  { title: '总大小', key: 'total', width: 120 },
  { title: '可用大小', key: 'free', width: 120 },
  { title: '已用大小', key: 'usable', width: 120 },
  {
    title: '使用率',
    key: 'usedPercent',
    width: 200,
    render: row => {
      const percent = parseFloat(row.usedPercent) || 0
      return h(NProgress, { type: 'line', percentage: percent, indicatorPlacement: 'inside', processing: percent > 80 })
    }
  }
]

async function loadServerInfo() {
  try {
    serverInfo.value = await monitorApi.serverInfo()
    updateCharts()
  } catch { /* ignore */ }
}

function updateCharts() {
  const now = new Date().toLocaleTimeString()
  timeLabels.push(now)
  if (timeLabels.length > 10) timeLabels.shift()

  const cpuLoad = serverInfo.value.cpu?.systemLoadAverage || 0
  cpuData.push(Math.min(cpuLoad * 10, 100))
  if (cpuData.length > 10) cpuData.shift()

  const heapUsed = parseInt(serverInfo.value.memory?.heapUsed?.replace(/[^\d]/g, '') || '0', 10)
  const heapMax = parseInt(serverInfo.value.memory?.heapMax?.replace(/[^\d]/g, '') || '1', 10)
  const memPercent = heapMax > 0 ? (heapUsed / heapMax) * 100 : 0
  memoryData.push(memPercent)
  if (memoryData.length > 10) memoryData.shift()

  if (!cpuChart && cpuChartRef.value) {
    import('echarts').then(echarts => {
      cpuChart = echarts.init(cpuChartRef.value!)
      memoryChart = echarts.init(memoryChartRef.value!)
      renderCharts()
    }).catch(() => {})
  } else {
    renderCharts()
  }
}

function renderCharts() {
  if (!cpuChart || !memoryChart) return

  cpuChart.setOption({
    title: { text: 'CPU负载', left: 'center' },
    xAxis: { type: 'category', data: timeLabels },
    yAxis: { type: 'value', max: 100 },
    series: [{ data: cpuData, type: 'line', smooth: true, areaStyle: {} }]
  })

  memoryChart.setOption({
    title: { text: '内存使用率 (%)', left: 'center' },
    xAxis: { type: 'category', data: timeLabels },
    yAxis: { type: 'value', max: 100 },
    series: [{ data: memoryData, type: 'line', smooth: true, areaStyle: {} }]
  })
}

onMounted(() => {
  loadServerInfo()
  timer = setInterval(loadServerInfo, 5000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  cpuChart?.dispose()
  memoryChart?.dispose()
})
</script>

<template>
  <div class="page-container">
    <NGrid :cols="2" :x-gap="16" :y-gap="16">
      <NGi>
        <NCard title="CPU信息" class="monitor-page-card">
          <NDescriptions :column="1" label-placement="left">
            <NDescriptionsItem label="操作系统">{{ serverInfo.cpu?.name }}</NDescriptionsItem>
            <NDescriptionsItem label="系统架构">{{ serverInfo.cpu?.arch }}</NDescriptionsItem>
            <NDescriptionsItem label="CPU核心数">{{ serverInfo.cpu?.availableProcessors }}</NDescriptionsItem>
            <NDescriptionsItem label="系统负载">{{ serverInfo.cpu?.systemLoadAverage?.toFixed(2) }}</NDescriptionsItem>
          </NDescriptions>
        </NCard>
      </NGi>
      <NGi>
        <NCard title="内存信息" class="monitor-page-card">
          <NDescriptions :column="1" label-placement="left">
            <NDescriptionsItem label="堆初始内存">{{ serverInfo.memory?.heapInit }}</NDescriptionsItem>
            <NDescriptionsItem label="堆已用内存">{{ serverInfo.memory?.heapUsed }}</NDescriptionsItem>
            <NDescriptionsItem label="堆最大内存">{{ serverInfo.memory?.heapMax }}</NDescriptionsItem>
            <NDescriptionsItem label="非堆已用内存">{{ serverInfo.memory?.nonHeapUsed }}</NDescriptionsItem>
          </NDescriptions>
        </NCard>
      </NGi>
      <NGi>
        <NCard title="JVM信息" class="monitor-page-card">
          <NDescriptions :column="1" label-placement="left">
            <NDescriptionsItem label="JVM名称">{{ serverInfo.jvm?.name }}</NDescriptionsItem>
            <NDescriptionsItem label="JVM版本">{{ serverInfo.jvm?.version }}</NDescriptionsItem>
            <NDescriptionsItem label="启动时间">{{ serverInfo.jvm?.startTime }}</NDescriptionsItem>
            <NDescriptionsItem label="运行时长">{{ serverInfo.jvm?.uptime }}</NDescriptionsItem>
          </NDescriptions>
        </NCard>
      </NGi>
      <NGi>
        <NCard title="服务器信息" class="monitor-page-card">
          <NDescriptions :column="1" label-placement="left">
            <NDescriptionsItem label="服务器名称">{{ serverInfo.sys?.hostName }}</NDescriptionsItem>
            <NDescriptionsItem label="服务器IP">{{ serverInfo.sys?.hostAddress }}</NDescriptionsItem>
            <NDescriptionsItem label="操作系统">{{ serverInfo.sys?.osName }}</NDescriptionsItem>
            <NDescriptionsItem label="系统版本">{{ serverInfo.sys?.osVersion }}</NDescriptionsItem>
          </NDescriptions>
        </NCard>
      </NGi>
    </NGrid>

    <NCard title="磁盘信息" class="monitor-page-card" style="margin-top: 16px">
      <NDataTable :columns="diskColumns" :data="serverInfo.disks || []" :row-key="(row: ServerDiskInfo) => row.path" />
    </NCard>

    <NCard title="实时监控图表" class="monitor-page-card" style="margin-top: 16px">
      <NGrid :cols="2" :x-gap="16">
        <NGi><div ref="cpuChartRef" class="server-chart-box" /></NGi>
        <NGi><div ref="memoryChartRef" class="server-chart-box" /></NGi>
      </NGrid>
    </NCard>
  </div>
</template>
