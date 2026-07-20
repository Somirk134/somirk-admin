<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NCard, NDataTable, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type OperLog } from '@/api/system'

const logs = ref<OperLog[]>([])

const columns: DataTableColumns<OperLog> = [
  { title: '时间', key: 'createdAt', width: 180 },
  { title: '模块', key: 'module', width: 100 },
  { title: '操作', key: 'action', ellipsis: { tooltip: true } },
  { title: '用户', key: 'username', width: 100 },
  { title: '方法', key: 'requestMethod', width: 80 },
  { title: 'URI', key: 'requestUri', ellipsis: { tooltip: true } },
  { title: 'IP', key: 'ip', width: 120 },
  { title: '耗时(ms)', key: 'durationMs', width: 90 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: row => h(NTag, { size: 'small', type: row.status === 'SUCCESS' ? 'success' : 'error' }, { default: () => row.status })
  }
]

async function load() {
  logs.value = await systemApi.operLogs()
}

onMounted(load)
</script>

<template>
  <PageShell title="操作日志" subtitle="记录系统管理模块的增删改操作，最近 200 条。">
    <NCard :bordered="false">
      <NDataTable :columns="columns" :data="logs" :bordered="false" :scroll-x="1200" />
    </NCard>
  </PageShell>
</template>
