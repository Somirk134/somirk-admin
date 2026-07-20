<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NInputNumber,
  NModal,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  NTreeSelect,
  useDialog,
  useMessage,
  type DataTableColumns,
  type TreeSelectOption
} from 'naive-ui'
import { AddOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import IconSelect from '@/components/IconSelect.vue'
import { systemApi } from '@/api/system'
import type { NavigationItem } from '@/types/navigation'
import { useNavigationStore } from '@/stores/navigation'
import { usePermissionStore } from '@/stores/permission'
import { resolveNavIcon } from '@/utils/icons'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()
const navigation = useNavigationStore()

const allMenus = ref<NavigationItem[]>([])
const loading = ref(false)
const showModal = ref(false)
const editing = ref(false)

const searchForm = reactive({ name: '', visible: null as string | null })
const form = ref({
  id: '',
  parentId: null as string | null,
  name: '',
  path: '',
  icon: '',
  permission: '',
  type: 'DIR',
  sort: 0,
  visible: true
})

const typeMap: Record<string, { text: string; type: 'info' | 'success' | 'warning' }> = {
  DIR: { text: '目录', type: 'info' },
  ROUTE: { text: '菜单', type: 'success' },
  BUTTON: { text: '按钮', type: 'warning' }
}

const visibleOptions = [
  { label: '显示', value: 'show' },
  { label: '隐藏', value: 'hide' }
]

const tableData = computed(() => {
  const visible = searchForm.visible === 'show' ? true : searchForm.visible === 'hide' ? false : null
  return filterMenus(allMenus.value, searchForm.name, visible)
})

const parentTreeOptions = computed(() => [
  { label: '顶级菜单', key: '__root__' },
  ...toParentOptions(allMenus.value, editing.value ? form.value.id : undefined)
])

const columns: DataTableColumns<NavigationItem> = [
  { title: '菜单名称', key: 'name', minWidth: 180, ellipsis: { tooltip: true } },
  {
    title: '类型',
    key: 'type',
    width: 90,
    render: row => {
      const info = typeMap[row.type] ?? { text: row.type, type: 'default' as const }
      return h(NTag, { size: 'small', type: info.type }, { default: () => info.text })
    }
  },
  {
    title: '图标',
    key: 'icon',
    width: 180,
    render: row => {
      const Icon = resolveNavIcon(row.icon, row.path)
      if (!Icon) return '-'
      return h(NSpace, { align: 'center', size: 4 }, {
        default: () => [
          h(NIcon, { size: 18 }, { default: () => h(Icon) }),
          h('span', { style: { fontSize: '12px', color: '#6b7280' } }, String(row.icon || ''))
        ]
      })
    }
  },
  { title: '路由地址', key: 'path', minWidth: 180, ellipsis: { tooltip: true }, render: row => row.path || '-' },
  { title: '权限标识', key: 'permission', minWidth: 160, ellipsis: { tooltip: true }, render: row => row.permission || '-' },
  { title: '排序', key: 'sort', width: 80 },
  {
    title: '可见',
    key: 'visible',
    width: 80,
    render: row => h(NTag, { size: 'small', type: row.visible ? 'success' : 'default' }, { default: () => (row.visible ? '是' : '否') })
  },
  {
    title: '操作',
    key: 'actions',
    width: 200,
    fixed: 'right',
    render: row => h(NSpace, null, {
      default: () => [
        row.type === 'DIR' && permission.can('system:menu:add')
          ? h(NButton, { size: 'small', onClick: () => openCreate(row.id) }, { default: () => '新增' })
          : null,
        permission.can('system:menu:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        permission.can('system:menu:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

function filterMenus(items: NavigationItem[], name: string, visible: boolean | null): NavigationItem[] {
  return items
    .map(item => {
      const children = filterMenus(item.children, name, visible)
      const matched = (!name || item.name.includes(name)) && (visible === null || item.visible === visible)
      if (matched || children.length) return { ...item, children }
      return null
    })
    .filter(Boolean) as NavigationItem[]
}

function toParentOptions(items: NavigationItem[], excludeId?: string): TreeSelectOption[] {
  return items
    .filter(item => item.id !== excludeId && item.type !== 'BUTTON')
    .map(item => ({
      label: item.name,
      key: item.id,
      children: item.children.length ? toParentOptions(item.children, excludeId) : undefined
    }))
}

async function load() {
  loading.value = true
  try {
    allMenus.value = await systemApi.menus()
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  // tableData is computed
}

function handleReset() {
  searchForm.name = ''
  searchForm.visible = null
}

function openCreate(parentId: string | null = null) {
  editing.value = false
  form.value = {
    id: '',
    parentId,
    name: '',
    path: '',
    icon: 'DocumentTextOutline',
    permission: '',
    type: parentId ? 'ROUTE' : 'DIR',
    sort: 0,
    visible: true
  }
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
    parentId: form.value.parentId || null,
    path: form.value.type === 'DIR' ? null : form.value.path || null,
    permission: form.value.type === 'BUTTON' ? form.value.permission : form.value.permission || null
  }
  await systemApi.saveMenu(payload)
  message.success('菜单已保存')
  showModal.value = false
  await load()
  await navigation.load(true)
}

async function remove(id: string) {
  dialog.warning({
    title: '提示',
    content: '确定删除该菜单吗？',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await systemApi.deleteMenu(id)
      message.success('菜单已删除')
      await load()
      await navigation.load(true)
    }
  })
}

onMounted(load)
</script>

<template>
  <PageShell title="菜单管理" subtitle="维护导航树结构，保存后侧边栏与动态路由会自动刷新。">
    <NCard :bordered="false" class="page-card">
      <div class="search-form">
        <NForm inline label-placement="left">
          <NFormItem label="菜单名称">
            <NInput v-model:value="searchForm.name" clearable placeholder="请输入菜单名称" />
          </NFormItem>
          <NFormItem label="可见">
            <NSelect v-model:value="searchForm.visible" clearable :options="visibleOptions" style="width: 120px" />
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

      <div class="table-toolbar">
        <NButton v-if="permission.can('system:menu:add')" type="primary" @click="openCreate()">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新增菜单
        </NButton>
      </div>

      <NDataTable
        :columns="columns"
        :data="tableData"
        :loading="loading"
        :row-key="row => row.id"
        default-expand-all
        :scroll-x="1200"
      />
    </NCard>

    <NModal v-model:show="showModal" preset="card" :title="editing ? '编辑菜单' : '新增菜单'" style="width: 650px" :mask-closable="false">
      <NForm label-placement="left" label-width="88">
        <NFormItem label="上级菜单">
          <NTreeSelect
            v-model:value="form.parentId"
            clearable
            placeholder="留空表示顶级菜单"
            :options="parentTreeOptions.filter(item => item.key !== '__root__')"
            default-expand-all
          />
        </NFormItem>
        <NFormItem label="菜单类型">
          <NRadioGroup v-model:value="form.type">
            <NRadio value="DIR">目录</NRadio>
            <NRadio value="ROUTE">菜单</NRadio>
            <NRadio value="BUTTON">按钮</NRadio>
          </NRadioGroup>
        </NFormItem>
        <NFormItem label="菜单名称"><NInput v-model:value="form.name" /></NFormItem>
        <NFormItem v-if="form.type !== 'BUTTON'" label="路由地址"><NInput v-model:value="form.path" placeholder="/system/user" /></NFormItem>
        <NFormItem v-if="form.type === 'BUTTON'" label="权限标识"><NInput v-model:value="form.permission" placeholder="system:user:add" /></NFormItem>
        <NFormItem v-if="form.type !== 'BUTTON'" label="图标"><IconSelect v-model="form.icon" /></NFormItem>
        <NFormItem v-if="form.type === 'ROUTE'" label="权限标识"><NInput v-model:value="form.permission" placeholder="system:user:list" /></NFormItem>
        <NFormItem label="排序"><NInputNumber v-model:value="form.sort" :min="0" style="width: 100%" /></NFormItem>
        <NFormItem v-if="form.type !== 'BUTTON'" label="是否可见">
          <NSwitch v-model:value="form.visible">
            <template #checked>显示</template>
            <template #unchecked>隐藏</template>
          </NSwitch>
        </NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" @click="save">确定</NButton>
        </NSpace>
      </template>
    </NModal>
  </PageShell>
</template>
