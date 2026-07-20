<script setup lang="ts">
import { computed, h, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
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
  NInputGroup,
  NModal,
  NPagination,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  NTooltip,
  useDialog,
  useMessage,
  type DataTableColumns,
  type FormInst,
  type FormRules
} from 'naive-ui'
import { AddOutline, ListOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import { monitorApi, type SysJob, type SysJobLog } from '@/api/monitor'
import { usePermissionStore } from '@/stores/permission'
import { shortId } from '@/utils/id'

const message = useMessage()
const dialog = useDialog()
const permission = usePermissionStore()

const searchForm = reactive({ jobName: '', jobGroup: '', status: null as number | null })
const statusOptions = [{ label: '正常', value: 1 }, { label: '暂停', value: 0 }]
const misfireOptions = [{ label: '立即执行', value: 1 }, { label: '执行一次', value: 2 }, { label: '放弃执行', value: 3 }]
const cronPresetOptions = [
  { label: '每5秒', value: '0/5 * * * * ?' },
  { label: '每10秒', value: '0/10 * * * * ?' },
  { label: '每30秒', value: '0/30 * * * * ?' },
  { label: '每分钟', value: '0 * * * * ?' },
  { label: '每5分钟', value: '0 0/5 * * * ?' },
  { label: '每10分钟', value: '0 0/10 * * * ?' },
  { label: '每15分钟', value: '0 0/15 * * * ?' },
  { label: '每30分钟', value: '0 0/30 * * * ?' },
  { label: '每小时', value: '0 0 * * * ?' },
  { label: '每天凌晨0点', value: '0 0 0 * * ?' },
  { label: '每天凌晨2点', value: '0 0 2 * * ?' },
  { label: '每天上午10点', value: '0 0 10 * * ?' },
  { label: '每天中午12点', value: '0 0 12 * * ?' },
  { label: '每周一凌晨2点', value: '0 0 2 ? * MON' },
  { label: '每月1号凌晨0点', value: '0 0 0 1 * ?' }
]

const tableData = ref<SysJob[]>([])
const loading = ref(false)
const stats = reactive({ totalCount: 0, successCount: 0, failCount: 0, dailyStats: [] as Array<Record<string, unknown>> })
const pieChartRef = ref<HTMLElement | null>(null)
const barChartRef = ref<HTMLElement | null>(null)
let pieChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
let barChart: { dispose: () => void; setOption: (opt: unknown) => void } | null = null
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })

const columns: DataTableColumns<SysJob> = [
  {
    title: 'ID',
    key: 'id',
    width: 88,
    render: row =>
      h(NTooltip, null, {
        trigger: () => h('span', { class: 'mono-id' }, shortId(row.id)),
        default: () => row.id
      })
  },
  { title: '任务名称', key: 'jobName', width: 150 },
  { title: '任务组名', key: 'jobGroup', width: 100 },
  { title: '调用目标', key: 'invokeTarget', ellipsis: { tooltip: true } },
  { title: 'cron表达式', key: 'cronExpression', width: 150 },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: row => h(NSwitch, {
      value: row.status === 1,
      size: 'small',
      disabled: !permission.can('monitor:job:edit'),
      onUpdateValue: (val: boolean) => handleChangeStatus(row, val ? 1 : 0)
    }, { checked: () => '正常', unchecked: () => '暂停' })
  },
  {
    title: '操作',
    key: 'actions',
    width: 280,
    fixed: 'right',
    render: row => {
      const buttons = [h(NButton, { size: 'small', onClick: () => handleShowLog(row) }, { default: () => '调度日志' })]
      if (permission.can('monitor:job:run')) {
        buttons.push(h(NButton, { size: 'small', onClick: () => handleRun(row) }, { default: () => '执行' }))
      }
      if (permission.can('monitor:job:edit')) {
        buttons.push(h(NButton, { size: 'small', onClick: () => handleEdit(row) }, { default: () => '编辑' }))
      }
      if (permission.can('monitor:job:delete')) {
        buttons.push(h(NButton, { size: 'small', type: 'error', onClick: () => handleDelete(row) }, { default: () => '删除' }))
      }
      return buttons.length > 0 ? h(NSpace, { class: 'table-actions' }, { default: () => buttons }) : '-'
    }
  }
]

const cronPresetSelect = ref<string | null>(null)
const modalVisible = ref(false)
const modalTitle = ref('新增任务')
const formRef = ref<FormInst | null>(null)
const submitLoading = ref(false)
const formData = reactive<SysJob>({
  id: undefined,
  jobName: '',
  jobGroup: 'DEFAULT',
  invokeTarget: '',
  cronExpression: '',
  misfirePolicy: 3,
  concurrent: 1,
  status: 0,
  remark: ''
})
const rules: FormRules = {
  jobName: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  invokeTarget: [{ required: true, message: '请输入调用目标', trigger: 'blur' }],
  cronExpression: [{ required: true, message: '请输入cron表达式', trigger: 'blur' }]
}

const showLogModal = ref(false)
const logFilter = ref<{ jobName: string; jobGroup: string } | null>(null)
const logModalTitle = computed(() => (logFilter.value ? `调度日志 - ${logFilter.value.jobName}` : '调度日志'))
const logData = ref<SysJobLog[]>([])
const logLoading = ref(false)
const logPagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })
const logColumns: DataTableColumns<SysJobLog> = [
  {
    title: 'ID',
    key: 'id',
    width: 88,
    render: row =>
      h(NTooltip, null, {
        trigger: () => h('span', { class: 'mono-id' }, shortId(row.id)),
        default: () => row.id
      })
  },
  { title: '任务名称', key: 'jobName', width: 120 },
  { title: '调用目标', key: 'invokeTarget', ellipsis: { tooltip: true } },
  { title: '日志信息', key: 'jobMessage', width: 100 },
  {
    title: '状态',
    key: 'status',
    width: 80,
    render: row => h(NTag, { type: row.status === 0 ? 'success' : 'error', size: 'small' }, { default: () => (row.status === 0 ? '成功' : '失败') })
  },
  { title: '开始时间', key: 'startTime', width: 170, ellipsis: { tooltip: true } },
  { title: '结束时间', key: 'stopTime', width: 170, ellipsis: { tooltip: true } }
]

watch(showLogModal, val => {
  if (val) {
    logPagination.page = 1
    loadLogData()
  } else {
    loadStats()
  }
})

async function loadData() {
  loading.value = true
  try {
    const res = await monitorApi.jobPage({
      page: pagination.page,
      pageSize: pagination.pageSize,
      jobName: searchForm.jobName || undefined,
      jobGroup: searchForm.jobGroup || undefined,
      status: searchForm.status
    })
    tableData.value = res.records
    pagination.itemCount = res.total
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    const res = await monitorApi.jobLogStatistics()
    stats.totalCount = res.totalCount ?? 0
    stats.successCount = res.successCount ?? 0
    stats.failCount = res.failCount ?? 0
    stats.dailyStats = (res.dailyStats ?? []) as Array<Record<string, unknown>>
    renderCharts()
  } catch { /* ignore */ }
}

function renderCharts() {
  import('echarts').then(echarts => {
    if (!pieChartRef.value || !barChartRef.value) return
    if (!pieChart) pieChart = echarts.init(pieChartRef.value)
    if (!barChart) barChart = echarts.init(barChartRef.value)

    const success = stats.successCount
    const fail = stats.failCount
    pieChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0 },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: { borderRadius: 6 },
        label: { show: true, formatter: '{b}: {c} ({d}%)' },
        data: (success + fail) > 0
          ? [
            { value: success, name: '成功', itemStyle: { color: '#18a058' } },
            { value: fail, name: '失败', itemStyle: { color: '#d03050' } }
          ]
          : [{ value: 1, name: '暂无数据', itemStyle: { color: '#e5e7eb' } }]
      }]
    })

    const daily = stats.dailyStats
    const dates = daily.map(d => String(d.exec_date ?? d.execDate ?? ''))
    const successData = daily.map(d => Number(d.success_count ?? d.successCount ?? 0))
    const failData = daily.map(d => Number(d.fail_count ?? d.failCount ?? 0))
    barChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['成功', '失败'], bottom: 0 },
      xAxis: { type: 'category', data: dates },
      yAxis: { type: 'value' },
      series: [
        { name: '成功', type: 'bar', data: successData, itemStyle: { color: '#18a058' } },
        { name: '失败', type: 'bar', data: failData, itemStyle: { color: '#d03050' } }
      ]
    })
  }).catch(() => {})
}

async function loadLogData() {
  logLoading.value = true
  try {
    const res = await monitorApi.jobLogPage({
      page: logPagination.page,
      pageSize: logPagination.pageSize,
      jobName: logFilter.value?.jobName,
      jobGroup: logFilter.value?.jobGroup
    })
    logData.value = res.records
    logPagination.itemCount = res.total
  } finally {
    logLoading.value = false
  }
}

function handleShowLog(row: SysJob) {
  logFilter.value = { jobName: row.jobName, jobGroup: row.jobGroup }
  showLogModal.value = true
}

function handleShowAllLogs() {
  logFilter.value = null
  showLogModal.value = true
}

function handleSearch() {
  pagination.page = 1
  loadData()
}

function handleReset() {
  searchForm.jobName = ''
  searchForm.jobGroup = ''
  searchForm.status = null
  handleSearch()
}

function handlePageChange(page: number) {
  pagination.page = page
  loadData()
}

function handlePageSizeChange(pageSize: number) {
  pagination.pageSize = pageSize
  pagination.page = 1
  loadData()
}

function handleLogPageChange(page: number) {
  logPagination.page = page
  loadLogData()
}

function handleLogPageSizeChange(pageSize: number) {
  logPagination.pageSize = pageSize
  logPagination.page = 1
  loadLogData()
}

function handleAdd() {
  modalTitle.value = '新增任务'
  Object.assign(formData, {
    id: undefined,
    jobName: '',
    jobGroup: 'DEFAULT',
    invokeTarget: '',
    cronExpression: '',
    misfirePolicy: 3,
    concurrent: 1,
    status: 0,
    remark: ''
  })
  cronPresetSelect.value = null
  modalVisible.value = true
}

function handleEdit(row: SysJob) {
  modalTitle.value = '编辑任务'
  Object.assign(formData, row)
  cronPresetSelect.value = null
  modalVisible.value = true
}

function applyCronPreset(value: string | null) {
  if (value) {
    formData.cronExpression = value
    cronPresetSelect.value = null
  }
}

async function handleSubmit() {
  try {
    await formRef.value?.validate()
    submitLoading.value = true
    if (formData.id) {
      await monitorApi.updateJob(formData.id, formData)
      message.success('更新成功')
    } else {
      await monitorApi.createJob(formData)
      message.success('创建成功')
    }
    modalVisible.value = false
    loadData()
    loadStats()
  } finally {
    submitLoading.value = false
  }
}

function handleDelete(row: SysJob) {
  dialog.warning({
    title: '提示',
    content: `确定要删除任务"${row.jobName}"吗？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      await monitorApi.deleteJob(row.id!)
      message.success('删除成功')
      loadData()
    }
  })
}

async function handleChangeStatus(row: SysJob, status: number) {
  await monitorApi.changeJobStatus(row.id!, status)
  message.success('操作成功')
  loadData()
}

async function handleRun(row: SysJob) {
  await monitorApi.runJob(row.id!)
  message.success('执行成功')
  loadStats()
}

onMounted(async () => {
  loadData()
  await nextTick()
  loadStats()
})

onUnmounted(() => {
  pieChart?.dispose()
  barChart?.dispose()
})
</script>

<template>
  <div class="page-container">
    <NCard class="page-layout monitor-page-card">
      <div class="stats-section">
        <div class="stats-cards">
          <NCard class="monitor-stat-card" size="small" :bordered="false">
            <div class="stat-item">
              <span class="stat-value">{{ stats.totalCount }}</span>
              <span class="stat-label">执行总数</span>
            </div>
          </NCard>
          <NCard class="monitor-stat-card success" size="small" :bordered="false">
            <div class="stat-item">
              <span class="stat-value">{{ stats.successCount }}</span>
              <span class="stat-label">成功</span>
            </div>
          </NCard>
          <NCard class="monitor-stat-card fail" size="small" :bordered="false">
            <div class="stat-item">
              <span class="stat-value">{{ stats.failCount }}</span>
              <span class="stat-label">失败</span>
            </div>
          </NCard>
        </div>
        <NGrid :cols="2" :x-gap="16" class="stats-charts">
          <NGi>
            <NCard title="成功/失败比例" size="small" class="monitor-chart-card">
              <div ref="pieChartRef" class="chart-box" />
            </NCard>
          </NGi>
          <NGi>
            <NCard title="近7日执行趋势" size="small" class="monitor-chart-card">
              <div ref="barChartRef" class="chart-box" />
            </NCard>
          </NGi>
        </NGrid>
      </div>

      <div class="search-form">
        <NForm inline :model="searchForm" label-placement="left">
          <NFormItem label="任务名称">
            <NInput v-model:value="searchForm.jobName" placeholder="请输入任务名称" clearable />
          </NFormItem>
          <NFormItem label="任务组名">
            <NInput v-model:value="searchForm.jobGroup" placeholder="请输入任务组名" clearable />
          </NFormItem>
          <NFormItem label="状态">
            <NSelect v-model:value="searchForm.status" placeholder="请选择状态" :options="statusOptions" clearable style="width: 120px" />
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
        <NSpace>
          <NButton v-if="permission.can('monitor:job:add')" type="primary" @click="handleAdd">
            <template #icon><NIcon><AddOutline /></NIcon></template>
            新增任务
          </NButton>
          <NButton @click="handleShowAllLogs">
            <template #icon><NIcon><ListOutline /></NIcon></template>
            调度日志
          </NButton>
        </NSpace>
      </div>

      <NDataTable :columns="columns" :data="tableData" :loading="loading" :row-key="(row: SysJob) => row.id!" :scroll-x="1200" remote />

      <div class="pagination-bar">
        <NPagination
          v-model:page="pagination.page"
          v-model:page-size="pagination.pageSize"
          :item-count="pagination.itemCount"
          :page-sizes="[10, 20, 50, 100]"
          show-size-picker
          show-quick-jumper
          @update:page="handlePageChange"
          @update:page-size="handlePageSizeChange"
        >
          <template #prefix>共 {{ pagination.itemCount }} 条</template>
        </NPagination>
      </div>
    </NCard>

    <NModal v-model:show="modalVisible" :title="modalTitle" preset="card" style="width: 600px" :mask-closable="false">
      <NForm ref="formRef" :model="formData" :rules="rules" label-placement="left" label-width="100">
        <NFormItem label="任务名称" path="jobName">
          <NInput v-model:value="formData.jobName" placeholder="请输入任务名称" />
        </NFormItem>
        <NFormItem label="任务组名" path="jobGroup">
          <NInput v-model:value="formData.jobGroup" placeholder="请输入任务组名" />
        </NFormItem>
        <NFormItem label="调用目标" path="invokeTarget">
          <NInput v-model:value="formData.invokeTarget" placeholder="请输入调用目标字符串 如: sampleTask.noParams" />
        </NFormItem>
        <NFormItem label="cron表达式" path="cronExpression">
          <NInputGroup>
            <NInput v-model:value="formData.cronExpression" placeholder="请输入cron表达式 如: 0/10 * * * * ?" />
            <NSelect
              v-model:value="cronPresetSelect"
              placeholder="常用"
              :options="cronPresetOptions"
              style="width: 140px; flex-shrink: 0"
              clearable
              @update:value="applyCronPreset"
            />
          </NInputGroup>
        </NFormItem>
        <NFormItem label="错误策略" path="misfirePolicy">
          <NSelect v-model:value="formData.misfirePolicy" :options="misfireOptions" />
        </NFormItem>
        <NFormItem label="并发执行" path="concurrent">
          <NRadioGroup v-model:value="formData.concurrent">
            <NRadio :value="0">允许</NRadio>
            <NRadio :value="1">禁止</NRadio>
          </NRadioGroup>
        </NFormItem>
        <NFormItem label="状态" path="status">
          <NSwitch v-model:value="formData.status" :checked-value="1" :unchecked-value="0">
            <template #checked>正常</template>
            <template #unchecked>暂停</template>
          </NSwitch>
        </NFormItem>
        <NFormItem label="备注" path="remark">
          <NInput v-model:value="formData.remark" type="textarea" placeholder="请输入备注" />
        </NFormItem>
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="modalVisible = false">取消</NButton>
          <NButton type="primary" :loading="submitLoading" @click="handleSubmit">确定</NButton>
        </NSpace>
      </template>
    </NModal>

    <NModal v-model:show="showLogModal" :title="logModalTitle" preset="card" style="width: 1000px">
      <NDataTable :columns="logColumns" :data="logData" :loading="logLoading" :row-key="(row: SysJobLog) => row.id!" size="small" remote />
      <div class="pagination-bar">
        <NPagination
          v-model:page="logPagination.page"
          v-model:page-size="logPagination.pageSize"
          :item-count="logPagination.itemCount"
          :page-sizes="[10, 20, 50, 100]"
          show-size-picker
          show-quick-jumper
          @update:page="handleLogPageChange"
          @update:page-size="handleLogPageSizeChange"
        >
          <template #prefix>共 {{ logPagination.itemCount }} 条</template>
        </NPagination>
      </div>
    </NModal>
  </div>
</template>
