import { writeFileSync } from 'fs'
const root = 'E:/code/Somirk-Admin/platform-web/src/views'

writeFileSync(`${root}/system/PostView.vue`, `<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NCard, NDataTable, NForm, NFormItem, NInput, NInputNumber, NModal, NSelect, NSpace, NTag, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type SystemPost } from '@/api/system'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const posts = ref<SystemPost[]>([])
const showModal = ref(false)
const editingId = ref<string | null>(null)
const form = ref({ code: '', name: '', sort: 0, status: 'ACTIVE' })

const columns: DataTableColumns<SystemPost> = [
  { title: '编码', key: 'code' },
  { title: '名称', key: 'name' },
  { title: '排序', key: 'sort' },
  { title: '状态', key: 'status', render: row => h(NTag, { size: 'small', type: row.status === 'ACTIVE' ? 'success' : 'warning' }, { default: () => row.status }) },
  { title: '操作', key: 'actions', render: row => h(NSpace, null, { default: () => [
    permission.can('system:post:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
    permission.can('system:post:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
  ].filter(Boolean) }) }
]

async function load() { posts.value = await systemApi.posts() }
function openCreate() { editingId.value = null; form.value = { code: '', name: '', sort: 0, status: 'ACTIVE' }; showModal.value = true }
function openEdit(row: SystemPost) { editingId.value = row.id; form.value = { code: row.code, name: row.name, sort: row.sort, status: row.status }; showModal.value = true }
async function save() {
  if (editingId.value) { await systemApi.updatePost(editingId.value, form.value); message.success('岗位已更新') }
  else { await systemApi.createPost(form.value); message.success('岗位已创建') }
  showModal.value = false; await load()
}
async function remove(id: string) { await systemApi.deletePost(id); message.success('岗位已删除'); await load() }
onMounted(load)
</script>
<template>
  <PageShell title="岗位管理" subtitle="维护岗位信息，供用户关联使用。">
    <template #extra><NButton v-if="permission.can('system:post:add')" type="primary" @click="openCreate">新增岗位</NButton></template>
    <NCard :bordered="false"><NDataTable :columns="columns" :data="posts" :bordered="false" /></NCard>
    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑岗位' : '新增岗位'" style="width: 520px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="编码"><NInput v-model:value="form.code" /></NFormItem>
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="排序"><NInputNumber v-model:value="form.sort" :min="0" /></NFormItem>
        <NFormItem label="状态"><NSelect v-model:value="form.status" :options="[{ label: 'ACTIVE', value: 'ACTIVE' }, { label: 'DISABLED', value: 'DISABLED' }]" /></NFormItem>
      </NForm>
      <template #footer><NSpace justify="end"><NButton @click="showModal = false">取消</NButton><NButton type="primary" @click="save">保存</NButton></NSpace></template>
    </NModal>
  </PageShell>
</template>`)

writeFileSync(`${root}/system/FileView.vue`, `<script setup lang="ts">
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
</template>`)

writeFileSync(`${root}/monitor/OnlineView.vue`, `<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { NButton, NCard, NDataTable, useMessage } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { monitorApi } from '@/api/integration'

const message = useMessage()
const rows = ref<Array<{ id: string; username: string; ip: string; loginTime: string }>>([])
const columns = [
  { title: '用户', key: 'username' },
  { title: 'IP', key: 'ip' },
  { title: '登录时间', key: 'loginTime' },
  { title: '操作', key: 'actions', render: () => h(NButton, { size: 'small', onClick: () => message.success('已强退（Mock）') }, { default: () => '强退' }) }
]
import { h } from 'vue'
onMounted(async () => { rows.value = await monitorApi.online() })
</script>
<template><PageShell title="在线用户" subtitle="当前在线会话（Mock）。"><NCard :bordered="false"><NDataTable :columns="columns" :data="rows" /></NCard></PageShell></template>`)

writeFileSync(`${root}/monitor/StatusView.vue`, `<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { NCard, NGrid, NGi, NStatistic } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { monitorApi } from '@/api/integration'
const status = ref({ cpu: 0, memory: 0, disk: 0, jvm: 0 })
onMounted(async () => { status.value = await monitorApi.status() })
</script>
<template>
  <PageShell title="系统状态" subtitle="服务运行指标（Mock）。">
    <NGrid cols="2 l:4" :x-gap="16" :y-gap="16">
      <NGi><NCard><NStatistic label="CPU" :value="status.cpu" suffix="%" /></NCard></NGi>
      <NGi><NCard><NStatistic label="内存" :value="status.memory" suffix="%" /></NCard></NGi>
      <NGi><NCard><NStatistic label="磁盘" :value="status.disk" suffix="%" /></NCard></NGi>
      <NGi><NCard><NStatistic label="JVM MB" :value="status.jvm" /></NCard></NGi>
    </NGrid>
  </PageShell>
</template>`)

writeFileSync(`${root}/dev/CodegenView.vue`, `<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { NButton, NCard, NCode, NSelect, NSpace, useMessage } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { codegenApi } from '@/api/integration'
const message = useMessage()
const tables = ref<Array<{ name: string; comment: string }>>([])
const selected = ref<string | null>(null)
const preview = ref({ vue: '', java: '' })
onMounted(async () => { tables.value = await codegenApi.tables(); selected.value = tables.value[0]?.name ?? null })
async function runPreview() {
  if (!selected.value) return
  preview.value = await codegenApi.preview(selected.value)
  message.success('已生成预览（Mock）')
}
</script>
<template>
  <PageShell title="代码生成" subtitle="选择数据表预览生成代码（Mock）。">
    <NCard :bordered="false">
      <NSpace align="center" style="margin-bottom: 16px">
        <NSelect v-model:value="selected" style="width: 240px" :options="tables.map(t => ({ label: t.comment + ' (' + t.name + ')', value: t.name }))" />
        <NButton type="primary" @click="runPreview">生成预览</NButton>
      </NSpace>
      <NCode v-if="preview.vue" :code="preview.vue" language="html" word-wrap style="margin-bottom: 12px" />
      <NCode v-if="preview.java" :code="preview.java" language="java" word-wrap />
    </NCard>
  </PageShell>
</template>`)

writeFileSync(`${root}/message/NoticeView.vue`, `<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NCard, NDataTable, NForm, NFormItem, NInput, NModal, NSpace, NTag, useMessage } from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { noticeApi } from '@/api/integration'

const message = useMessage()
const rows = ref<Array<{ id: string; title: string; content: string; status: string; pinned: boolean; createdAt: string }>>([])
const showModal = ref(false)
const form = ref({ title: '', content: '', status: 'PUBLISHED', pinned: false })
const columns = [
  { title: '标题', key: 'title' },
  { title: '状态', key: 'status', render: (row: any) => h(NTag, { size: 'small', type: row.status === 'PUBLISHED' ? 'success' : 'default' }, { default: () => row.status }) },
  { title: '置顶', key: 'pinned', render: (row: any) => row.pinned ? '是' : '否' },
  { title: '时间', key: 'createdAt' },
  { title: '操作', key: 'actions', render: (row: any) => h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) }
]
async function load() { rows.value = await noticeApi.list() }
async function save() { await noticeApi.create(form.value); message.success('公告已发布'); showModal.value = false; await load() }
async function remove(id: string) { await noticeApi.remove(id); message.success('已删除'); await load() }
onMounted(load)
</script>
<template>
  <PageShell title="通知公告" subtitle="系统公告管理（Mock）。">
    <template #extra><NButton type="primary" @click="showModal = true">发布公告</NButton></template>
    <NCard :bordered="false"><NDataTable :columns="columns" :data="rows" /></NCard>
    <NModal v-model:show="showModal" preset="card" title="发布公告" style="width: 560px">
      <NForm label-placement="left" label-width="80">
        <NFormItem label="标题"><NInput v-model:value="form.title" /></NFormItem>
        <NFormItem label="内容"><NInput v-model:value="form.content" type="textarea" :rows="4" /></NFormItem>
      </NForm>
      <template #footer><NSpace justify="end"><NButton @click="showModal = false">取消</NButton><NButton type="primary" @click="save">发布</NButton></NSpace></template>
    </NModal>
  </PageShell>
</template>`)

console.log('views batch 1 ok')
