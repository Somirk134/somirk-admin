<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NButtonGroup,
  NCard,
  NCheckbox,
  NCode,
  NDropdown,
  NEmpty,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NPagination,
  NSelect,
  NSpace,
  NSpin,
  NUpload,
  useDialog,
  useMessage,
  type UploadCustomRequestOptions
} from 'naive-ui'
import {
  AddOutline,
  CloudUploadOutline,
  CodeSlashOutline,
  DocumentOutline,
  DocumentTextOutline,
  EllipsisHorizontalOutline,
  FolderOutline,
  GridOutline,
  ImageOutline,
  ListOutline,
  SearchOutline
} from '@vicons/ionicons5'
import { fileApi, fileGroupApi, type FileGroupItem, type FileItem } from '@/api/integration'
import { usePermissionStore } from '@/stores/permission'
import { useThemeStore } from '@/stores/theme'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()
const themeStore = useThemeStore()

const typeTabs = [
  { label: '图片', value: 'image' },
  { label: '视频', value: 'video' },
  { label: '文件', value: 'other' }
]

const activeType = ref('image')
const activeTabStyle = computed(() => ({
  color: '#fff',
  fontWeight: '500',
  background: themeStore.primaryColor,
  boxShadow: '0 2px 6px rgba(0, 0, 0, 0.15)'
}))

const groups = ref<FileGroupItem[]>([])
const ungroupedCount = ref(0)
const activeGroupId = ref<'all' | 'ungrouped' | string>('all')

const viewMode = ref<'list' | 'grid'>('grid')
const searchName = ref('')
const files = ref<FileItem[]>([])
const loading = ref(false)
const selectedIds = ref<string[]>([])
const pagination = reactive({ page: 1, pageSize: 20, itemCount: 0 })

const showGroupModal = ref(false)
const editingGroup = ref<FileGroupItem | null>(null)
const groupForm = reactive({ name: '' })

const showMoveModal = ref(false)
const moveTargetGroupId = ref<string>('')

const showRenameModal = ref(false)
const renameValue = ref('')
const renamingFile = ref<FileItem | null>(null)

const previewVisible = ref(false)
const previewFile = ref<FileItem | null>(null)

const isDragging = ref(false)
let dragCounter = 0

const groupMenuOptions = [
  { label: '编辑', key: 'edit' },
  { label: '删除', key: 'delete' }
]

const moveGroupOptions = computed(() => [
  { label: '未分组', value: '' },
  ...groups.value.map(group => ({ label: group.name, value: group.id }))
])

const isAllSelected = computed(() => files.value.length > 0 && selectedIds.value.length === files.value.length)
const isIndeterminate = computed(() => selectedIds.value.length > 0 && selectedIds.value.length < files.value.length)

function getUploadGroupId() {
  if (activeGroupId.value === 'all' || activeGroupId.value === 'ungrouped') return null
  return activeGroupId.value
}

function getSuffix(name: string) {
  const index = name.lastIndexOf('.')
  return index >= 0 ? name.slice(index).toLowerCase() : ''
}

function isImage(file: FileItem | null) {
  return file?.mimeType?.startsWith('image/') ?? false
}

function isVideo(file: FileItem | null) {
  return file?.mimeType?.startsWith('video/') ?? false
}

function isText(file: FileItem | null) {
  if (!file) return false
  const suffix = getSuffix(file.name)
  return file.mimeType?.startsWith('text/') || ['.txt', '.md', '.json', '.js', '.ts', '.vue'].includes(suffix)
}

function isPreviewable(file: FileItem) {
  return isImage(file) || isVideo(file) || isText(file)
}

function getFileIcon(file: FileItem) {
  const suffix = getSuffix(file.name)
  if (['.doc', '.docx', '.xls', '.xlsx', '.pdf', '.txt', '.md'].includes(suffix)) return DocumentTextOutline
  if (['.js', '.ts', '.vue'].includes(suffix)) return CodeSlashOutline
  if (isImage(file)) return ImageOutline
  return DocumentOutline
}

function getFileIconColor(file: FileItem) {
  const suffix = getSuffix(file.name)
  if (['.doc', '.docx'].includes(suffix)) return '#2b579a'
  if (['.xls', '.xlsx'].includes(suffix)) return '#217346'
  if (suffix === '.pdf') return '#f40f02'
  return '#9ca3af'
}

function formatFileSize(bytes: number) {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return `${parseFloat((bytes / Math.pow(k, i)).toFixed(2))} ${sizes[i]}`
}

async function loadGroups() {
  const res = await fileGroupApi.list()
  groups.value = res.groups
  ungroupedCount.value = res.ungroupedCount
}

async function loadFiles() {
  loading.value = true
  selectedIds.value = []
  try {
    const res = await fileApi.page({
      page: pagination.page,
      pageSize: pagination.pageSize,
      groupId: activeGroupId.value === 'all' ? undefined : activeGroupId.value,
      fileCategory: activeType.value,
      originalName: searchName.value || undefined
    })
    files.value = res.records
    pagination.itemCount = res.total
  } finally {
    loading.value = false
  }
}

function handlePageSizeChange(pageSize: number) {
  pagination.pageSize = pageSize
  pagination.page = 1
  loadFiles()
}

function selectGroup(groupId: 'all' | 'ungrouped' | string) {
  activeGroupId.value = groupId
  pagination.page = 1
  loadFiles()
}

function toggleSelect(file: FileItem) {
  const index = selectedIds.value.indexOf(file.id)
  if (index === -1) selectedIds.value.push(file.id)
  else selectedIds.value.splice(index, 1)
}

function handleSelectAll(checked: boolean) {
  selectedIds.value = checked ? files.value.map(file => file.id) : []
}

function handleGroupAction(key: string, group: FileGroupItem) {
  if (key === 'edit') {
    editingGroup.value = group
    groupForm.name = group.name
    showGroupModal.value = true
  } else if (key === 'delete') {
    dialog.warning({
      title: '提示',
      content: `确定要删除分组"${group.name}"吗？分组内的文件将移动到"未分组"。`,
      positiveText: '确定',
      negativeText: '取消',
      onPositiveClick: async () => {
        await fileGroupApi.remove(group.id)
        message.success('删除成功')
        if (activeGroupId.value === group.id) selectGroup('all')
        await loadGroups()
      }
    })
  }
}

async function handleSaveGroup() {
  const name = groupForm.name.trim()
  if (!name) {
    message.warning('请输入分组名称')
    return false
  }
  if (editingGroup.value) {
    await fileGroupApi.update(editingGroup.value.id, name)
    message.success('更新成功')
  } else {
    await fileGroupApi.create(name)
    message.success('创建成功')
  }
  showGroupModal.value = false
  editingGroup.value = null
  groupForm.name = ''
  await loadGroups()
  return true
}

function openCreateGroup() {
  editingGroup.value = null
  groupForm.name = ''
  showGroupModal.value = true
}

async function handleUpload({ file, onFinish, onError }: UploadCustomRequestOptions) {
  if (!file.file) {
    onError()
    return
  }
  try {
    await fileApi.upload(file.file as File, getUploadGroupId())
    message.success('上传成功')
    onFinish()
    await Promise.all([loadFiles(), loadGroups()])
  } catch {
    onError()
  }
}

function handleDragOver() {
  dragCounter += 1
  isDragging.value = true
}

function handleDragLeave() {
  dragCounter -= 1
  if (dragCounter <= 0) {
    dragCounter = 0
    isDragging.value = false
  }
}

async function handleDrop(e: DragEvent) {
  isDragging.value = false
  dragCounter = 0
  const droppedFiles = e.dataTransfer?.files
  if (!droppedFiles?.length || !permission.can('system:file:upload')) return
  const groupId = getUploadGroupId()
  for (const item of Array.from(droppedFiles)) {
    try {
      await fileApi.upload(item, groupId)
      message.success(`${item.name} 上传成功`)
    } catch {
      message.error(`${item.name} 上传失败`)
    }
  }
  await Promise.all([loadFiles(), loadGroups()])
}

function handlePreview(file: FileItem) {
  previewFile.value = file
  previewVisible.value = true
}

function handleDownload(file: FileItem) {
  if (!file.url || file.url === '#') {
    message.warning('该文件暂不支持下载')
    return
  }
  const link = document.createElement('a')
  link.href = file.url
  link.download = file.name
  link.target = '_blank'
  link.click()
}

function handleRename(file: FileItem) {
  renamingFile.value = file
  renameValue.value = file.name
  showRenameModal.value = true
}

async function handleSaveRename() {
  if (!renameValue.value.trim()) {
    message.warning('请输入文件名')
    return false
  }
  await fileApi.rename(renamingFile.value!.id, renameValue.value.trim())
  message.success('重命名成功')
  showRenameModal.value = false
  await loadFiles()
  return true
}

function handleDelete(file: FileItem) {
  dialog.warning({
    title: '提示',
    content: `确定要删除文件"${file.name}"吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await fileApi.remove(file.id)
      message.success('删除成功')
      await Promise.all([loadFiles(), loadGroups()])
    }
  })
}

function handleBatchDelete() {
  dialog.warning({
    title: '提示',
    content: `确定要删除选中的 ${selectedIds.value.length} 个文件吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await fileApi.removeBatch(selectedIds.value)
      message.success('删除成功')
      selectedIds.value = []
      await Promise.all([loadFiles(), loadGroups()])
    }
  })
}

async function handleMoveFiles() {
  await fileApi.moveToGroup(selectedIds.value, moveTargetGroupId.value || null)
  message.success('移动成功')
  showMoveModal.value = false
  selectedIds.value = []
  await Promise.all([loadFiles(), loadGroups()])
}

onMounted(async () => {
  await loadGroups()
  await loadFiles()
})
</script>

<template>
  <div class="page-container">
    <div class="file-layout somirk-file-layout">
      <NCard class="group-card" size="small">
        <template #header>
          <div class="card-header">文件分组</div>
        </template>

        <div class="type-tabs">
          <div
            v-for="tab in typeTabs"
            :key="tab.value"
            class="type-tab"
            :class="{ active: activeType === tab.value }"
            :style="activeType === tab.value ? activeTabStyle : undefined"
            @click="activeType = tab.value; loadFiles()"
          >
            {{ tab.label }}
          </div>
        </div>

        <div class="group-list-wrapper">
          <div class="group-list">
            <div class="group-item" :class="{ active: activeGroupId === 'all' }" @click="selectGroup('all')">
              <NIcon><FolderOutline /></NIcon>
              <span class="group-name">全部</span>
            </div>
            <div class="group-item" :class="{ active: activeGroupId === 'ungrouped' }" @click="selectGroup('ungrouped')">
              <NIcon><FolderOutline /></NIcon>
              <span class="group-name">未分组</span>
              <span v-if="ungroupedCount > 0" class="group-count">{{ ungroupedCount }}</span>
            </div>
            <div
              v-for="group in groups"
              :key="group.id"
              class="group-item"
              :class="{ active: activeGroupId === group.id }"
              @click="selectGroup(group.id)"
            >
              <NIcon><FolderOutline /></NIcon>
              <span class="group-name">{{ group.name }}</span>
              <span v-if="group.fileCount && group.fileCount > 0" class="group-count">{{ group.fileCount }}</span>
              <NDropdown
                v-if="permission.can('system:file:upload')"
                trigger="click"
                :options="groupMenuOptions"
                @select="(key: string) => handleGroupAction(key, group)"
              >
                <NIcon class="group-more" @click.stop><EllipsisHorizontalOutline /></NIcon>
              </NDropdown>
            </div>
          </div>
        </div>

        <template #footer>
          <NButton v-if="permission.can('system:file:upload')" block dashed size="small" @click="openCreateGroup">
            <template #icon><NIcon><AddOutline /></NIcon></template>
            新增分组
          </NButton>
        </template>
      </NCard>

      <NCard class="file-list-card" size="small">
        <template #header>
          <div class="toolbar">
            <div class="toolbar-left">
              <NUpload
                v-if="permission.can('system:file:upload')"
                :custom-request="handleUpload"
                :show-file-list="false"
                :multiple="true"
              >
                <NButton type="primary">
                  <template #icon><NIcon><CloudUploadOutline /></NIcon></template>
                  上传
                </NButton>
              </NUpload>
              <NButton :disabled="selectedIds.length === 0 || !permission.can('system:file:delete')" @click="handleBatchDelete">
                删除
              </NButton>
              <NButton :disabled="selectedIds.length === 0 || !permission.can('system:file:upload')" @click="showMoveModal = true">
                移动
              </NButton>
            </div>
            <div class="toolbar-right">
              <NInput
                v-model:value="searchName"
                placeholder="请输入文件名称"
                clearable
                style="width: 200px"
                @keyup.enter="loadFiles"
              >
                <template #suffix>
                  <NIcon style="cursor: pointer" @click="loadFiles"><SearchOutline /></NIcon>
                </template>
              </NInput>
              <NButtonGroup>
                <NButton :type="viewMode === 'list' ? 'primary' : 'default'" @click="viewMode = 'list'">
                  <template #icon><NIcon><ListOutline /></NIcon></template>
                </NButton>
                <NButton :type="viewMode === 'grid' ? 'primary' : 'default'" @click="viewMode = 'grid'">
                  <template #icon><NIcon><GridOutline /></NIcon></template>
                </NButton>
              </NButtonGroup>
            </div>
          </div>
        </template>

        <div
          class="file-manager-body"
          @dragover.prevent="handleDragOver"
          @dragleave.prevent="handleDragLeave"
          @drop.prevent="handleDrop"
        >
          <Transition name="fade">
            <div v-if="isDragging" class="drag-overlay">
              <div class="drag-content">
                <NIcon size="64" color="#fff"><CloudUploadOutline /></NIcon>
                <h3>松开鼠标上传文件</h3>
                <p>支持多文件同时上传</p>
              </div>
            </div>
          </Transition>

          <div class="select-all-bar">
            <NCheckbox :checked="isAllSelected" :indeterminate="isIndeterminate" @update:checked="handleSelectAll">
              全选
            </NCheckbox>
          </div>

          <div class="file-content-wrapper">
            <NSpin :show="loading" class="file-spin">
              <div v-if="files.length === 0" class="empty-state">
                <NEmpty description="暂无数据">
                  <template #extra>
                    <p class="upload-hint">
                      <NIcon size="16"><CloudUploadOutline /></NIcon>
                      支持拖拽文件到此区域批量上传
                    </p>
                  </template>
                </NEmpty>
              </div>

              <div v-else-if="viewMode === 'grid'" class="file-grid somirk-file-grid">
                <div
                  v-for="file in files"
                  :key="file.id"
                  class="file-card somirk-file-card"
                  :class="{ selected: selectedIds.includes(file.id) }"
                  @click="toggleSelect(file)"
                >
                  <div class="file-checkbox" @click.stop>
                    <NCheckbox :checked="selectedIds.includes(file.id)" @update:checked="toggleSelect(file)" />
                  </div>
                  <div class="file-preview" @click.stop="handlePreview(file)">
                    <img v-if="isImage(file)" :src="file.url" alt="">
                    <video v-else-if="isVideo(file)" :src="file.url" />
                    <div v-else class="file-icon">
                      <NIcon size="48" :color="getFileIconColor(file)">
                        <component :is="getFileIcon(file)" />
                      </NIcon>
                    </div>
                  </div>
                  <div class="file-name" :title="file.name">{{ file.name }}</div>
                  <div class="file-actions">
                    <a @click.stop="handleRename(file)">重命名</a>
                    <span>|</span>
                    <a @click.stop="handleDownload(file)">下载</a>
                    <span v-if="isPreviewable(file)">|</span>
                    <a v-if="isPreviewable(file)" @click.stop="handlePreview(file)">查看</a>
                  </div>
                </div>
              </div>

              <div v-else class="file-list">
                <div
                  v-for="file in files"
                  :key="file.id"
                  class="file-row"
                  :class="{ selected: selectedIds.includes(file.id) }"
                  @click="toggleSelect(file)"
                >
                  <div class="file-checkbox" @click.stop>
                    <NCheckbox :checked="selectedIds.includes(file.id)" @update:checked="toggleSelect(file)" />
                  </div>
                  <div class="file-preview-small" @click.stop="handlePreview(file)">
                    <img v-if="isImage(file)" :src="file.url" alt="">
                    <NIcon v-else size="32" :color="getFileIconColor(file)">
                      <component :is="getFileIcon(file)" />
                    </NIcon>
                  </div>
                  <div class="file-info">
                    <div class="file-name">{{ file.name }}</div>
                    <div class="file-meta">
                      <span>{{ formatFileSize(file.size) }}</span>
                      <span>{{ file.createdAt }}</span>
                    </div>
                  </div>
                  <div class="file-actions" @click.stop>
                    <NButton size="small" quaternary @click="handlePreview(file)">预览</NButton>
                    <NButton size="small" quaternary @click="handleDownload(file)">下载</NButton>
                    <NButton size="small" quaternary @click="handleRename(file)">重命名</NButton>
                    <NButton v-if="permission.can('system:file:delete')" size="small" quaternary type="error" @click="handleDelete(file)">删除</NButton>
                  </div>
                </div>
              </div>
            </NSpin>
          </div>
        </div>

        <template #footer>
          <div class="pagination-bar">
            <NPagination
              v-model:page="pagination.page"
              v-model:page-size="pagination.pageSize"
              :item-count="pagination.itemCount"
              :page-sizes="[10, 20, 50, 100]"
              show-size-picker
              show-quick-jumper
              @update:page="loadFiles"
              @update:page-size="handlePageSizeChange"
            >
              <template #prefix>共 {{ pagination.itemCount }} 条</template>
            </NPagination>
          </div>
        </template>
      </NCard>
    </div>

    <NModal v-model:show="showGroupModal" preset="dialog" :title="editingGroup ? '编辑分组' : '新增分组'">
      <NForm :model="groupForm">
        <NFormItem label="分组名称" required>
          <NInput v-model:value="groupForm.name" placeholder="请输入分组名称" />
        </NFormItem>
      </NForm>
      <template #action>
        <NSpace>
          <NButton @click="showGroupModal = false">取消</NButton>
          <NButton type="primary" @click="handleSaveGroup">确定</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="showMoveModal" preset="dialog" title="移动到分组">
      <NForm>
        <NFormItem label="目标分组">
          <NSelect v-model:value="moveTargetGroupId" :options="moveGroupOptions" placeholder="请选择分组" />
        </NFormItem>
      </NForm>
      <template #action>
        <NSpace>
          <NButton @click="showMoveModal = false">取消</NButton>
          <NButton type="primary" @click="handleMoveFiles">确定</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="showRenameModal" preset="dialog" title="重命名">
      <NForm>
        <NFormItem label="文件名">
          <NInput v-model:value="renameValue" placeholder="请输入新文件名" />
        </NFormItem>
      </NForm>
      <template #action>
        <NSpace>
          <NButton @click="showRenameModal = false">取消</NButton>
          <NButton type="primary" @click="handleSaveRename">确定</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="previewVisible" preset="card" title="文件预览" style="width: 800px">
      <div class="preview-container">
        <img v-if="isImage(previewFile)" :src="previewFile?.url" alt="预览" class="preview-image">
        <video v-else-if="isVideo(previewFile)" :src="previewFile?.url" controls class="preview-video" />
        <div v-else-if="isText(previewFile)" class="preview-text">
          <NCode :code="previewFile?.name ?? ''" language="text" />
        </div>
        <div v-else class="preview-other">
          <NIcon size="64"><DocumentOutline /></NIcon>
          <p>{{ previewFile?.name }}</p>
          <p class="field-hint">该文件类型暂不支持预览</p>
          <NButton type="primary" @click="previewFile && handleDownload(previewFile)">下载文件</NButton>
        </div>
      </div>
    </NModal>
  </div>
</template>
