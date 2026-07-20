<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NCard,
  NDataTable,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NIcon,
  NInput,
  NInputNumber,
  NModal,
  NPagination,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  NTree,
  useDialog,
  useMessage,
  type DataTableColumns,
  type TreeOption
} from 'naive-ui'
import { AddOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { systemApi, type DataScope, type SystemRole } from '@/api/system'
import type { NavigationItem } from '@/types/navigation'
import { usePermissionStore } from '@/stores/permission'
import { DATA_SCOPE_LABELS, filterAssignableMenus } from '@/utils/navigation'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const allRoles = ref<SystemRole[]>([])
const menuTree = ref<NavigationItem[]>([])
const loading = ref(false)
const showModal = ref(false)
const editingId = ref<string | null>(null)
const checkedMenuKeys = ref<string[]>([])

const searchForm = reactive({ name: '', status: null as string | null })
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const statusOptions = [
  { label: '启用', value: 'ACTIVE' },
  { label: '禁用', value: 'DISABLED' }
]

const form = ref({
  code: '',
  name: '',
  sort: 0,
  status: 'ACTIVE',
  dataScope: 'ALL' as DataScope,
  remark: ''
})

const dataScopeOptions = [
  { label: '全部数据权限', value: 'ALL' as DataScope },
  { label: '仅本人数据权限', value: 'SELF' as DataScope }
]

const assignableMenuTree = computed(() => filterAssignableMenus(menuTree.value))
const menuTreeOptions = computed<TreeOption[]>(() => toTreeOptions(assignableMenuTree.value))

const filteredRoles = computed(() => {
  let rows = [...allRoles.value]
  if (searchForm.name) rows = rows.filter(item => item.name.includes(searchForm.name) || item.code.includes(searchForm.name))
  if (searchForm.status) rows = rows.filter(item => (item.status ?? 'ACTIVE') === searchForm.status)
  pagination.itemCount = rows.length
  const start = (pagination.page - 1) * pagination.pageSize
  return rows.slice(start, start + pagination.pageSize)
})

const columns: DataTableColumns<SystemRole> = [
  { title: '角色名称', key: 'name', width: 140 },
  { title: '角色编码', key: 'code', width: 140 },
  { title: '排序', key: 'sort', width: 80, render: row => row.sort ?? 0 },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: row => h(NTag, { size: 'small', type: (row.status ?? 'ACTIVE') === 'ACTIVE' ? 'success' : 'error' }, { default: () => ((row.status ?? 'ACTIVE') === 'ACTIVE' ? '启用' : '禁用') })
  },
  { title: '成员数', key: 'memberCount', width: 90 },
  {
    title: '数据权限',
    key: 'dataScope',
    width: 130,
    render: row => DATA_SCOPE_LABELS[row.dataScope ?? 'ALL'] ?? '全部数据权限'
  },
  { title: '备注', key: 'remark', ellipsis: { tooltip: true }, render: row => row.remark || '-' },
  { title: '创建时间', key: 'createdAt', width: 170, render: row => row.createdAt || '-' },
  {
    title: '操作',
    key: 'actions',
    width: 180,
    fixed: 'right',
    render: row => h(NSpace, null, {
      default: () => [
        permission.can('system:role:edit') ? h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }) : null,
        !row.builtIn && permission.can('system:role:delete') ? h(NButton, { size: 'small', type: 'error', onClick: () => remove(row.id) }, { default: () => '删除' }) : null
      ].filter(Boolean)
    })
  }
]

function toTreeOptions(items: NavigationItem[]): TreeOption[] {
  return items.map(item => ({
    key: item.id,
    label: item.name,
    children: item.children.length ? toTreeOptions(item.children) : undefined
  }))
}

function collectPermissions(items: NavigationItem[], checkedIds: string[]): string[] {
  const permissions = new Set<string>()
  const visit = (nodes: NavigationItem[]) => {
    for (const node of nodes) {
      if (checkedIds.includes(node.id) && node.permission) permissions.add(node.permission)
      if (node.children.length) visit(node.children)
    }
  }
  visit(items)
  return [...permissions]
}

function deriveCheckedMenuIds(items: NavigationItem[], codes: string[]): string[] {
  const ids: string[] = []
  const visit = (nodes: NavigationItem[]) => {
    for (const node of nodes) {
      if (node.permission && codes.includes(node.permission)) ids.push(node.id)
      if (node.children.length) visit(node.children)
    }
  }
  visit(items)
  return ids
}

async function load() {
  loading.value = true
  try {
    const [roleRows, menus] = await Promise.all([systemApi.roles(), systemApi.menus()])
    allRoles.value = roleRows
    menuTree.value = menus
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
}

function handleReset() {
  searchForm.name = ''
  searchForm.status = null
  handleSearch()
}

function openCreate() {
  editingId.value = null
  form.value = { code: '', name: '', sort: 0, status: 'ACTIVE', dataScope: 'ALL', remark: '' }
  checkedMenuKeys.value = []
  showModal.value = true
}

function openEdit(row: SystemRole) {
  editingId.value = row.id
  form.value = {
    code: row.code,
    name: row.name,
    sort: row.sort ?? 0,
    status: row.status ?? 'ACTIVE',
    dataScope: row.dataScope ?? 'ALL',
    remark: row.remark ?? ''
  }
  checkedMenuKeys.value = deriveCheckedMenuIds(assignableMenuTree.value, row.permissionCodes)
  showModal.value = true
}

async function save() {
  try {
    const permissionCodes = collectPermissions(assignableMenuTree.value, checkedMenuKeys.value)
    const payload = { ...form.value, permissionCodes }
    if (editingId.value) {
      await systemApi.updateRole(editingId.value, payload)
      message.success('角色已更新')
    } else {
      await systemApi.createRole(payload)
      message.success('角色已创建')
    }
    showModal.value = false
    await load()
  } catch (error) {
    message.error(error instanceof Error ? error.message : '保存失败')
  }
}

async function remove(id: string) {
  dialog.warning({
    title: '提示',
    content: '确定删除该角色吗？',
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        await systemApi.deleteRole(id)
        message.success('角色已删除')
        await load()
      } catch (error) {
        message.error(error instanceof Error ? error.message : '删除失败')
      }
    }
  })
}

onMounted(load)
</script>

<template>
  <PageShell title="角色管理" subtitle="配置角色与菜单权限，仅对当前系统已开放模块生效。">
      <NCard size="small" bordered class="page-card">
      <div class="search-form">
        <NForm inline label-placement="left">
          <NFormItem label="角色名称">
            <NInput v-model:value="searchForm.name" clearable placeholder="请输入角色名称" />
          </NFormItem>
          <NFormItem label="状态">
            <NSelect v-model:value="searchForm.status" clearable :options="statusOptions" style="width: 120px" />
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
        <NButton v-if="permission.can('system:role:add')" type="primary" @click="openCreate">
          <template #icon><NIcon><AddOutline /></NIcon></template>
          新增角色
        </NButton>
      </div>

      <NDataTable
        class="data-table-framed"
        :columns="columns"
        :data="filteredRoles"
        :loading="loading"
        :row-key="row => row.id"
        :scroll-x="1100"
        bordered
        single-line
        size="small"
      />

      <div class="pagination-bar">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50]"
          show-size-picker
        />
      </div>
    </NCard>

    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑角色' : '新增角色'" style="width: 700px" :mask-closable="false">
      <NForm label-placement="left" label-width="88">
        <NGrid :cols="2" :x-gap="16">
          <NGi>
            <NFormItem label="角色名称"><NInput v-model:value="form.name" /></NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="角色编码"><NInput v-model:value="form.code" :disabled="!!editingId" /></NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="排序"><NInputNumber v-model:value="form.sort" :min="0" style="width: 100%" /></NFormItem>
          </NGi>
          <NGi>
            <NFormItem label="状态">
              <NSwitch v-model:value="form.status" checked-value="ACTIVE" unchecked-value="DISABLED">
                <template #checked>启用</template>
                <template #unchecked>禁用</template>
              </NSwitch>
            </NFormItem>
          </NGi>
        </NGrid>
        <NFormItem label="菜单权限">
          <div class="menu-tree-wrapper">
            <NTree
              :data="menuTreeOptions"
              :checked-keys="checkedMenuKeys"
              checkable
              cascade
              block-line
              @update:checked-keys="keys => (checkedMenuKeys = keys as string[])"
            />
          </div>
          <p class="field-hint">首页等公共页面无需授权，登录后所有角色均可访问。</p>
        </NFormItem>
        <NFormItem label="数据权限">
          <NSelect v-model:value="form.dataScope" :options="dataScopeOptions" style="width: 100%" />
          <p class="field-hint">控制业务数据可见范围。当前未开放部门管理，仅支持「全部 / 本人」两种范围。</p>
        </NFormItem>
        <NFormItem label="备注"><NInput v-model:value="form.remark" type="textarea" placeholder="请输入备注" /></NFormItem>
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
