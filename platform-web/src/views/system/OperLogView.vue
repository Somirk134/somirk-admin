<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NDataTable, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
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
  <div class="content-stack">
    <header class="page-heading">
      <div>
        <span class="eyebrow">SYSTEM</span>
        <h1>操作日志</h1>
        <p>记录系统管理模块的增删改操作，最近 200 条。</p>
      </div>
    </header>
    <section class="surface-card admin-table">
      <NDataTable :columns="columns" :data="logs" :bordered="false" :scroll-x="1200" />
    </section>
  </div>
</template>
