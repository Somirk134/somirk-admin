<script setup lang="ts">
import { computed, h, onMounted, ref } from 'vue'
import { NButton, NDataTable, NForm, NFormItem, NInput, NInputNumber, NModal, NSelect, NSpace, NSwitch, useMessage } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { systemApi } from '@/api/system'
import type { NavigationItem } from '@/types/navigation'
import { useNavigationStore } from '@/stores/navigation'
import { usePermissionStore } from '@/stores/permission'

const message = useMessage()
const permission = usePermissionStore()
const navigation = useNavigationStore()
const menus = ref<NavigationItem[]>([])
const flatMenus = computed(() => flatten(menus.value))
const showModal = ref(false)
const editing = ref(false)
const form = ref({
  id: '',
  parentId: null as string | null,
  name: '',
  path: '',
  icon: '',
  permission: '',
  type: 'ROUTE',
  sort: 100,
  visible: true
})

const parentOptions = computed(() => flatMenus.value.map(item => ({ label: item.name, value: item.id })))

const columns: DataTableColumns<NavigationItem> = [
  { title: '名称', key: 'name' },
  { title: '路径', key: 'path' },
  { title: '类型', key: 'type' },
  { title: '权限码', key: 'permission' },
  { title: '排序', key: 'sort' },
  {
    title: '操作',
    key: 'actions',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:menu:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        permission.can('system:menu:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

function flatten(items: NavigationItem[]): NavigationItem[] {
  const result: NavigationItem[] = []
  const visit = (nodes: NavigationItem[]) => {
    for (const node of nodes) {
      result.push(node)
      if (node.children.length) visit(node.children)
    }
  }
  visit(items)
  return result
}

async function load() {
  menus.value = await systemApi.menus()
}

function openCreate() {
  editing.value = false
  form.value = { id: '', parentId: null, name: '', path: '', icon: '', permission: '', type: 'ROUTE', sort: 100, visible: true }
  showModal.value = true
}

function openEdit(row: NavigationItem) {
  editing.value = true
  form.value = {
    id: row.id,
    parentId: row.parentId,
    name: row.name,
    path: row.path ?? '',
    icon: row.icon ?? '',
    permission: row.permission ?? '',
    type: row.type,
    sort: row.sort,
    visible: row.visible
  }
  showModal.value = true
}

async function save() {
  const payload = {
    ...form.value,
    id: form.value.id || `menu-${Date.now()}`,
    parentId: form.value.parentId || null
  }
  await systemApi.saveMenu(payload)
  message.success('菜单已保存')
  showModal.value = false
  await load()
  await navigation.load(true)
}

async function remove(id: string) {
  await systemApi.deleteMenu(id)
  message.success('菜单已删除')
  await load()
  await navigation.load(true)
}

onMounted(load)
</script>

<template>
  <div class="content-stack">
    <header class="page-heading">
      <div>
        <span class="eyebrow">SYSTEM</span>
        <h1>菜单管理</h1>
        <p>维护导航树，保存后动态路由会自动刷新。</p>
      </div>
      <NButton v-if="permission.can('system:menu:add')" type="primary" @click="openCreate">新增菜单</NButton>
    </header>
    <section class="surface-card admin-table">
      <NDataTable :columns="columns" :data="flatMenus" :bordered="false" />
    </section>
    <NModal v-model:show="showModal" preset="card" :title="editing ? '编辑菜单' : '新增菜单'" style="width: 560px">
      <NForm label-placement="left" label-width="80">
        <NFormItem v-if="editing" label="ID"><NInput v-model:value="form.id" disabled /></NFormItem>
        <NFormItem label="上级"><NSelect v-model:value="form.parentId" clearable :options="parentOptions" /></NFormItem>
        <NFormItem label="名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem label="路径"><NInput v-model:value="form.path" placeholder="/system/user" /></NFormItem>
        <NFormItem label="图标"><NInput v-model:value="form.icon" placeholder="user" /></NFormItem>
        <NFormItem label="权限码"><NInput v-model:value="form.permission" /></NFormItem>
        <NFormItem label="类型">
          <NSelect v-model:value="form.type" :options="[{ label: '目录', value: 'DIR' }, { label: '路由', value: 'ROUTE' }]" />
        </NFormItem>
        <NFormItem label="排序"><NInputNumber v-model:value="form.sort" :min="0" /></NFormItem>
        <NFormItem label="可见"><NSwitch v-model:value="form.visible" /></NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" @click="save">保存</NButton>
        </NSpace>
      </template>
    </NModal>
  </div>
</template>
