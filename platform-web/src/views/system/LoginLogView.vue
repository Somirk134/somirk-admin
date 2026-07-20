<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NCard, NDataTable, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type LoginLog } from '@/api/system'

const logs = ref<LoginLog[]>([])

const columns: DataTableColumns<LoginLog> = [
  { title: '时间', key: 'createdAt', width: 180 },
  { title: '用户名', key: 'username', width: 120 },
  { title: 'IP', key: 'ip', width: 140 },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: row => h(NTag, { size: 'small', type: row.status === 'SUCCESS' ? 'success' : 'error' }, { default: () => row.status })
  },
  { title: '说明', key: 'message', ellipsis: { tooltip: true } }
]

async function load() {
  logs.value = await systemApi.loginLogs()
}

onMounted(load)
</script>

<template>
  <PageShell title="登录日志" subtitle="记录登录成功与失败事件，最近 200 条。">
    <NCard :bordered="false">
      <NDataTable :columns="columns" :data="logs" :bordered="false" />
    </NCard>
  </PageShell>
</template>
