<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NCard, NDataTable, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { fileApi } from '@/api/integration'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const files = ref<Array<{ id: string; name: string; url: string; size: number; storageType: string; createdAt: string }>>([])
const columns: DataTableColumns<(typeof files.value)[number]> = [
  { title: '文件名', key: 'name' },
  { title: '存储', key: 'storageType', render: row => h(NTag, { size: 'small' }, { default: () => row.storageType }) },
  { title: '大小', key: 'size', render: row => Math.round(row.size / 1024) + ' KB' },
  { title: '上传时间', key: 'createdAt' },
  { title: '操作', key: 'actions', render: row => permission.can('system:file:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null }
]
async function load() { files.value = await fileApi.list() }
async function remove(id: string) { await fileApi.remove(id); message.success('已删除'); await load() }
onMounted(load)
</script>
<template>
  <PageShell title="文件管理" subtitle="查看当前主存储配置下的文件列表（Mock）。">
    <NCard :bordered="false"><NDataTable :columns="columns" :data="files" :bordered="false" /></NCard>
  </PageShell>
</template>