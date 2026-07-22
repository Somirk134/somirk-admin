import type { CodegenFile, GenColumn, GenPreset, GenTable } from '@/api/codegen'

const AUDIT_FIELDS = new Set(['id', 'created_at', 'updated_at', 'create_time', 'update_time', 'create_by', 'update_by', 'deleted'])

const JAVA_TYPE_OPTIONS = ['String', 'Integer', 'Long', 'Boolean', 'BigDecimal', 'UUID', 'Instant', 'LocalDateTime']

export function tableNameToClassName(tableName: string) {
  return tableName
    .replace(/^(sys_|biz_)/, '')
    .replace(/_([a-z])/g, (_, c: string) => c.toUpperCase())
    .replace(/^./, c => c.toUpperCase())
}

export function tableNameToBusinessName(tableName: string) {
  return tableName
    .replace(/^(sys_|biz_)/, '')
    .replace(/_/g, '')
}

export function columnNameToJavaField(columnName: string) {
  return columnName.replace(/_([a-z])/g, (_, c: string) => c.toUpperCase())
}

export function inferJavaType(columnType: string) {
  const type = columnType.toLowerCase()
  if (type.includes('uuid')) return 'UUID'
  if (type.includes('bigint')) return 'Long'
  if (type.includes('int')) return 'Integer'
  if (type.includes('bool')) return 'Boolean'
  if (type.includes('decimal') || type.includes('numeric')) return 'BigDecimal'
  if (type.includes('timestamp') || type.includes('timestamptz') || type.includes('datetime')) return 'Instant'
  if (type.includes('date')) return 'Instant'
  return 'String'
}

export function inferHtmlType(column: Pick<GenColumn, 'columnName' | 'columnType' | 'javaType'>) {
  const name = column.columnName.toLowerCase()
  const type = column.columnType.toLowerCase()
  if (name.includes('status') || name.endsWith('_type') || name === 'type' || name.includes('sex')) return 'select'
  if (type.includes('text') || name.includes('content') || name.includes('description')) return 'textarea'
  if (type.includes('timestamp') || type.includes('datetime') || type.includes('date')) return 'datetime'
  if (name.startsWith('is_') || type.includes('bool')) return 'switch'
  if (name.includes('avatar') || name.includes('image') || name.includes('cover')) return 'imageUpload'
  if (name.includes('file') || name.includes('attachment')) return 'fileUpload'
  return 'input'
}

export function buildDefaultColumn(
  columnName: string,
  columnComment: string,
  columnType: string,
  sort: number
): GenColumn {
  const javaField = columnNameToJavaField(columnName)
  const isPk = columnName === 'id' ? 1 : 0
  const isAudit = AUDIT_FIELDS.has(columnName)
  const javaType = inferJavaType(columnType)
  return {
    columnName,
    columnComment: columnComment || columnName,
    columnType,
    javaType,
    javaField,
    isPk: isPk as 0 | 1,
    isIncrement: (columnName === 'id' ? 1 : 0) as 0 | 1,
    isRequired: (isPk || ['name', 'title', 'code', 'username'].some(k => columnName.includes(k)) ? 1 : 0) as 0 | 1,
    isInsert: (isAudit ? 0 : 1) as 0 | 1,
    isEdit: (isAudit || columnName === 'id' ? 0 : 1) as 0 | 1,
    isList: (isAudit && columnName !== 'id' ? 0 : 1) as 0 | 1,
    isQuery: (['name', 'title', 'code', 'status', 'username'].some(k => columnName.includes(k)) ? 1 : 0) as 0 | 1,
    queryType: columnName.includes('name') || columnName.includes('title') ? 'LIKE' : 'EQ',
    htmlType: inferHtmlType({ columnName, columnType, javaType }),
    dictType: columnName.includes('status') ? 'sys_user_status' : undefined,
    sort
  }
}

export function buildImportDefaults(
  tableName: string,
  tableComment: string,
  columns: Array<{ columnName: string; columnComment: string; columnType: string }>,
  author = 'Somirk'
) {
  const className = tableNameToClassName(tableName)
  const businessName = tableNameToBusinessName(tableName)
  const moduleName = tableName.startsWith('biz_') ? 'biz' : 'system'
  return {
    tableName,
    tableComment,
    className,
    moduleName,
    businessName,
    functionName: tableComment || className,
    packageName: `com.somirk.platform.core.${moduleName}`,
    author,
    preset: 'fullstack' as GenPreset,
    formLayout: 'grid' as const,
    genType: 'crud' as const,
    parentMenuId: moduleName === 'system' ? 'nav-system' : 'nav-dev',
    genPath: '/',
    remark: '',
    columns: columns.map((col, index) => buildDefaultColumn(col.columnName, col.columnComment, col.columnType, index + 1))
  }
}

function listColumns(table: GenTable) {
  return table.columns.filter(col => col.isList).sort((a, b) => a.sort - b.sort)
}

function formColumns(table: GenTable) {
  return table.columns.filter(col => col.isInsert || col.isEdit).sort((a, b) => a.sort - b.sort)
}

function queryColumns(table: GenTable) {
  return table.columns.filter(col => col.isQuery).sort((a, b) => a.sort - b.sort)
}

function javaImports(table: GenTable) {
  const types = new Set(table.columns.map(col => col.javaType))
  const lines: string[] = []
  if (types.has('UUID')) lines.push('import java.util.UUID;')
  if (types.has('Instant') || types.has('LocalDateTime')) lines.push('import java.time.Instant;')
  if (types.has('BigDecimal')) lines.push('import java.math.BigDecimal;')
  return lines.join('\n')
}

function tsType(javaType: string) {
  if (javaType === 'Integer' || javaType === 'Long') return 'number'
  if (javaType === 'Boolean') return 'boolean'
  return 'string'
}

function backendBasePath(table: GenTable) {
  return `platform-backend/platform-core/src/main/java/${table.packageName.replace(/\./g, '/')}`
}

function renderTableColumn(col: GenColumn) {
  if (col.htmlType === 'switch' || col.javaType === 'Boolean') {
    return `  { title: '${col.columnComment}', key: '${col.javaField}', width: 90, render: row => h(NTag, { size: 'small', type: row.${col.javaField} ? 'success' : 'default' }, { default: () => row.${col.javaField} ? '是' : '否' }) }`
  }
  if (col.htmlType === 'select' && col.dictType) {
    return `  { title: '${col.columnComment}', key: '${col.javaField}', width: 120, render: row => dictLabel('${col.dictType}', row.${col.javaField}) }`
  }
  return `  { title: '${col.columnComment}', key: '${col.javaField}', ellipsis: { tooltip: true } }`
}

function renderSearchField(col: GenColumn) {
  if (col.htmlType === 'select' || col.htmlType === 'radio') {
    const options = col.dictType
      ? `dictOptions('${col.dictType}')`
      : `[{ label: '选项1', value: '1' }, { label: '选项2', value: '2' }]`
    return `        <NFormItem label="${col.columnComment}">
          <NSelect v-model:value="searchForm.${col.javaField}" :options="${options}" clearable placeholder="请选择${col.columnComment}" />
        </NFormItem>`
  }
  if (col.htmlType === 'datetime') {
    return `        <NFormItem label="${col.columnComment}">
          <NDatePicker v-model:value="searchForm.${col.javaField}" type="datetime" clearable />
        </NFormItem>`
  }
  return `        <NFormItem label="${col.columnComment}">
          <NInput v-model:value="searchForm.${col.javaField}" placeholder="请输入${col.columnComment}" clearable />
        </NFormItem>`
}

function renderFormField(col: GenColumn, grid: boolean) {
  const wrap = (inner: string) => (grid
    ? `          <NGi>
            ${inner}
          </NGi>`
    : `        ${inner}`)

  const itemStart = `<NFormItem label="${col.columnComment}" path="${col.javaField}">`
  const itemEnd = '</NFormItem>'

  if (col.htmlType === 'textarea' || col.htmlType === 'editor') {
    return wrap(`${itemStart}
              <NInput v-model:value="formData.${col.javaField}" type="textarea" :rows="${col.htmlType === 'editor' ? 4 : 3}" placeholder="请输入${col.columnComment}" />
            ${itemEnd}`)
  }
  if (col.htmlType === 'switch') {
    return wrap(`${itemStart}
              <NSwitch v-model:value="formData.${col.javaField}" />
            ${itemEnd}`)
  }
  if (col.htmlType === 'select' || col.htmlType === 'radio') {
    const options = col.dictType
      ? `dictOptions('${col.dictType}')`
      : `[{ label: '选项1', value: '1' }, { label: '选项2', value: '2' }]`
  const control = col.htmlType === 'radio'
      ? `<NRadioGroup v-model:value="formData.${col.javaField}"><NSpace><NRadio v-for="item in ${options}" :key="item.value" :value="item.value">{{ item.label }}</NRadio></NSpace></NRadioGroup>`
      : `<NSelect v-model:value="formData.${col.javaField}" :options="${options}" placeholder="请选择${col.columnComment}" />`
    return wrap(`${itemStart}
              ${control}
            ${itemEnd}`)
  }
  if (col.htmlType === 'datetime') {
    return wrap(`${itemStart}
              <NDatePicker v-model:value="formData.${col.javaField}" type="datetime" style="width: 100%" />
            ${itemEnd}`)
  }
  if (col.htmlType === 'imageUpload' || col.htmlType === 'fileUpload') {
    return wrap(`${itemStart}
              <NInput v-model:value="formData.${col.javaField}" placeholder="请输入${col.htmlType === 'imageUpload' ? '图片' : '文件'}地址" />
            ${itemEnd}`)
  }
  return wrap(`${itemStart}
              <NInput v-model:value="formData.${col.javaField}" placeholder="请输入${col.columnComment}" />
            ${itemEnd}`)
}

function defaultValue(col: GenColumn) {
  if (col.javaType === 'Boolean') return 'false'
  if (col.javaType === 'Integer' || col.javaType === 'Long') return '0'
  return "''"
}

function generateEntity(table: GenTable): CodegenFile {
  const fields = table.columns
    .map(col => `    private ${col.javaType} ${col.javaField};`)
    .join('\n')
  const getters = table.columns.map(col => `
    public ${col.javaType} get${col.javaField.charAt(0).toUpperCase()}${col.javaField.slice(1)}() {
        return ${col.javaField};
    }

    public void set${col.javaField.charAt(0).toUpperCase()}${col.javaField.slice(1)}(${col.javaType} ${col.javaField}) {
        this.${col.javaField} = ${col.javaField};
    }`).join('\n')

  const content = `package ${table.packageName}.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;
${javaImports(table)}

@Table("${table.tableName}")
public class ${table.className} {
${fields}
${getters}
}
`
  return {
    name: `${table.className}.java`,
    path: `${backendBasePath(table)}/entity/${table.className}.java`,
    language: 'java',
    content
  }
}

function generateMapper(table: GenTable): CodegenFile {
  const content = `package ${table.packageName}.mapper;

import com.mybatisflex.core.BaseMapper;
import ${table.packageName}.entity.${table.className};
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ${table.className}Mapper extends BaseMapper<${table.className}> {
}
`
  return {
    name: `${table.className}Mapper.java`,
    path: `${backendBasePath(table)}/mapper/${table.className}Mapper.java`,
    language: 'java',
    content
  }
}

function generateService(table: GenTable): CodegenFile {
  const pkField = table.columns.find(col => col.isPk)?.javaField ?? 'id'
  const content = `package ${table.packageName}.service;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import ${table.packageName}.entity.${table.className};
import ${table.packageName}.mapper.${table.className}Mapper;
import com.somirk.platform.shared.api.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ${table.className}Service {

    private final ${table.className}Mapper mapper;

    public ${table.className}Service(${table.className}Mapper mapper) {
        this.mapper = mapper;
    }

    public PageResult<${table.className}> page(int page, int pageSize) {
        Page<${table.className}> result = mapper.paginate(page, pageSize, QueryWrapper.create().orderBy("${pkField}", false));
        return PageResult.of(result.getRecords(), result.getTotalRow(), page, pageSize);
    }

    public List<${table.className}> list() {
        return mapper.selectListByQuery(QueryWrapper.create().orderBy("${pkField}", false));
    }

    public ${table.className} get(UUID id) {
        return mapper.selectOneById(id);
    }

    @Transactional
    public ${table.className} create(${table.className} body) {
        mapper.insert(body);
        return body;
    }

    @Transactional
    public ${table.className} update(UUID id, ${table.className} body) {
        body.set${pkField.charAt(0).toUpperCase()}${pkField.slice(1)}(id);
        mapper.update(body);
        return body;
    }

    @Transactional
    public void remove(UUID id) {
        mapper.deleteById(id);
    }
}
`
  return {
    name: `${table.className}Service.java`,
    path: `${backendBasePath(table)}/service/${table.className}Service.java`,
    language: 'java',
    content
  }
}

function generateController(table: GenTable): CodegenFile {
  const content = `package ${table.packageName}.web;

import ${table.packageName}.entity.${table.className};
import ${table.packageName}.service.${table.className}Service;
import com.somirk.platform.shared.api.PageResult;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/${table.moduleName}/${table.businessName}")
public class ${table.className}Controller {

    private final ${table.className}Service service;

    public ${table.className}Controller(${table.className}Service service) {
        this.service = service;
    }

    @GetMapping("/page")
    @PreAuthorize("@permission.check('system:${table.businessName}:list')")
    public PageResult<${table.className}> page(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int pageSize) {
        return service.page(page, pageSize);
    }

    @GetMapping
    @PreAuthorize("@permission.check('system:${table.businessName}:list')")
    public List<${table.className}> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public ${table.className} get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    public ${table.className} create(@RequestBody ${table.className} body) {
        return service.create(body);
    }

    @PutMapping("/{id}")
    public ${table.className} update(@PathVariable UUID id, @RequestBody ${table.className} body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    public void remove(@PathVariable UUID id) {
        service.remove(id);
    }
}
`
  return {
    name: `${table.className}Controller.java`,
    path: `${backendBasePath(table)}/web/${table.className}Controller.java`,
    language: 'java',
    content
  }
}

function generateApiTs(table: GenTable): CodegenFile {
  const ifaceFields = table.columns
    .filter(col => col.isList || col.isInsert || col.isEdit)
    .map(col => `  ${col.javaField}${col.isRequired ? '' : '?'}: ${tsType(col.javaType)}`)
    .join('\n')
  const content = `import { api, type PageResult } from './client'

export interface ${table.className} {
${ifaceFields}
}

export const ${table.businessName}Api = {
  page: (params: { page?: number; pageSize?: number }) => {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
    })
    const qs = search.toString()
    return api<PageResult<${table.className}>>(\`/api/v1/${table.moduleName}/${table.businessName}/page\${qs ? \`?\${qs}\` : ''}\`)
  },
  list: () => api<${table.className}[]>(\`/api/v1/${table.moduleName}/${table.businessName}\`),
  get: (id: string) => api<${table.className}>(\`/api/v1/${table.moduleName}/${table.businessName}/\${id}\`),
  create: (body: Partial<${table.className}>) => api<${table.className}>(\`/api/v1/${table.moduleName}/${table.businessName}\`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }),
  update: (id: string, body: Partial<${table.className}>) => api<${table.className}>(\`/api/v1/${table.moduleName}/${table.businessName}/\${id}\`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }),
  remove: (id: string) => api<void>(\`/api/v1/${table.moduleName}/${table.businessName}/\${id}\`, { method: 'DELETE' })
}
`
  return {
    name: `${table.businessName}.ts`,
    path: `platform-web/src/api/${table.businessName}.ts`,
    language: 'typescript',
    content
  }
}

function generateVuePage(table: GenTable): CodegenFile {
  const cols = listColumns(table)
  const queries = queryColumns(table)
  const forms = formColumns(table)
  const grid = table.formLayout === 'grid'
  const searchFields = queries.map(renderSearchField).join('\n')
  const tableCols = cols.map(renderTableColumn).join(',\n')
  const formItems = forms.map(col => renderFormField(col, grid)).join('\n')
  const formDataInit = forms.map(col => `  ${col.javaField}: ${defaultValue(col)}`).join(',\n')
  const searchInit = queries.map(col => `  ${col.javaField}: ${col.javaType === 'Boolean' ? 'null' : "''"}`).join(',\n')
  const dictTypes = [...new Set(forms.filter(col => col.dictType).map(col => col.dictType!))]
  const dictImport = dictTypes.length
    ? `import { systemApi } from '@/api/system'\n`
    : ''
  const dictState = dictTypes.length
    ? `const dictMap = ref<Record<string, Array<{ label: string; value: string }>>>({})\n\nfunction dictOptions(type: string) {\n  return dictMap.value[type] ?? []\n}\n\nfunction dictLabel(type: string, value: string) {\n  return dictOptions(type).find(item => item.value === value)?.label ?? value ?? '-'\n}\n`
    : ''
  const dictLoad = dictTypes.length
    ? `\nasync function loadDicts() {\n  const types = await systemApi.dictTypes()\n  const data = await Promise.all(types.map(async type => ({ code: type.code, items: await systemApi.dictData(type.code) })))\n  dictMap.value = Object.fromEntries(data.map(item => [item.code, item.items.map(row => ({ label: row.label, value: row.value }))]))\n}\n`
    : ''
  const onMountedBody = dictTypes.length ? '  await Promise.all([load(), loadDicts()])' : '  await load()'

  const content = `<script setup lang="ts">
import { h, onMounted, reactive, ref } from 'vue'
import {
  NButton,
  NDataTable,
  NDatePicker,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NInput,
  NModal,
  NPagination,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
  useDialog,
  useMessage,
  type DataTableColumns
} from 'naive-ui'
import { AddOutline, RefreshOutline, SearchOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { ${table.businessName}Api, type ${table.className} } from '@/api/${table.businessName}'
${dictImport}const message = useMessage()
const dialog = useDialog()
const rows = ref<${table.className}[]>([])
const loading = ref(false)
const showModal = ref(false)
const editingId = ref<string | null>(null)
const pagination = reactive({ page: 1, pageSize: 10, itemCount: 0 })
const searchForm = reactive({${searchInit ? `\n${searchInit}` : ''}
})
const formData = reactive<Partial<${table.className}>>({${formDataInit ? `\n${formDataInit}` : ''}
})
${dictState}
const columns: DataTableColumns<${table.className}> = [
${tableCols},
  {
    title: '操作',
    key: 'actions',
    width: 180,
    fixed: 'right',
    render: row => h(NSpace, { class: 'table-actions', size: 'small' }, {
      default: () => [
        h(NButton, { size: 'small', onClick: () => openEdit(row) }, { default: () => '编辑' }),
        h(NButton, { size: 'small', type: 'error', onClick: () => handleDelete(row) }, { default: () => '删除' })
      ]
    })
  }
]

async function load() {
  loading.value = true
  try {
    const res = await ${table.businessName}Api.page({ page: pagination.page, pageSize: pagination.pageSize })
    rows.value = res.records
    pagination.itemCount = res.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  void load()
}

function handleReset() {
  Object.assign(searchForm, {${searchInit}})
  pagination.page = 1
  void load()
}

function openCreate() {
  editingId.value = null
  Object.assign(formData, {${formDataInit}})
  showModal.value = true
}

function openEdit(row: ${table.className}) {
  editingId.value = String((row as Record<string, unknown>).id ?? '')
  Object.assign(formData, row)
  showModal.value = true
}

async function handleSubmit() {
  if (editingId.value) await ${table.businessName}Api.update(editingId.value, formData)
  else await ${table.businessName}Api.create(formData)
  message.success('保存成功')
  showModal.value = false
  await load()
}

function handleDelete(row: ${table.className}) {
  dialog.warning({
    title: '确认删除',
    content: '删除后不可恢复，是否继续？',
    positiveText: '删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      await ${table.businessName}Api.remove(String((row as Record<string, unknown>).id ?? ''))
      message.success('删除成功')
      await load()
    }
  })
}
${dictLoad}
onMounted(async () => {
${onMountedBody}
})
</script>

<template>
  <PageShell>
    <div class="search-form">
      <NForm inline label-placement="left">
${searchFields || '        <!-- 可在代码生成器里勾选查询字段 -->'}
        <NFormItem>
          <NSpace>
            <NButton type="primary" @click="handleSearch">
              <template #icon><SearchOutline /></template>
              搜索
            </NButton>
            <NButton @click="handleReset">
              <template #icon><RefreshOutline /></template>
              重置
            </NButton>
            <NButton type="primary" @click="openCreate">
              <template #icon><AddOutline /></template>
              新增
            </NButton>
          </NSpace>
        </NFormItem>
      </NForm>
    </div>

    <NDataTable :columns="columns" :data="rows" :loading="loading" :scroll-x="1000" />

    <div class="pagination-container">
      <NPagination
        v-model:page="pagination.page"
        v-model:page-size="pagination.pageSize"
        :item-count="pagination.itemCount"
        :page-sizes="[10, 20, 50]"
        show-size-picker
        @update:page="load"
        @update:page-size="() => { pagination.page = 1; load() }"
      />
    </div>

    <NModal v-model:show="showModal" preset="card" :title="editingId ? '编辑${table.functionName}' : '新增${table.functionName}'" style="width: ${grid ? '760px' : '640px'}">
      <NForm :model="formData" label-placement="left" label-width="96">
${grid ? '        <NGrid :cols="2" :x-gap="16">\n' + formItems + '\n        </NGrid>' : formItems}
      </NForm>
      <template #footer>
        <NSpace justify="end">
          <NButton @click="showModal = false">取消</NButton>
          <NButton type="primary" @click="handleSubmit">保存</NButton>
        </NSpace>
      </template>
    </NModal>
  </PageShell>
</template>
`
  return {
    name: `${table.className}View.vue`,
    path: `platform-web/src/views/${table.moduleName}/${table.className}View.vue`,
    language: 'html',
    content
  }
}

function pgType(columnType: string, javaType: string) {
  const type = columnType.toLowerCase()
  if (type.includes('uuid')) return 'UUID'
  if (type.includes('varchar')) return columnType.toUpperCase()
  if (type.includes('text')) return 'TEXT'
  if (type.includes('int')) return 'INTEGER'
  if (type.includes('bigint')) return 'BIGINT'
  if (type.includes('bool')) return 'BOOLEAN'
  if (type.includes('decimal') || type.includes('numeric')) return columnType.toUpperCase()
  if (type.includes('timestamp') || type.includes('datetime')) return 'TIMESTAMPTZ'
  if (javaType === 'UUID') return 'UUID'
  if (javaType === 'Integer' || javaType === 'Long') return 'BIGINT'
  if (javaType === 'Boolean') return 'BOOLEAN'
  if (javaType === 'Instant' || javaType === 'LocalDateTime') return 'TIMESTAMPTZ'
  return 'VARCHAR(255)'
}

export function generateCreateTableSql(table: GenTable): CodegenFile {
  const lines = table.columns
    .sort((a, b) => a.sort - b.sort)
    .map(col => {
      const comment = col.columnComment ? ` -- ${col.columnComment}` : ''
      if (col.isPk) {
        return `  ${col.columnName} ${pgType(col.columnType, col.javaType)} PRIMARY KEY${comment}`
      }
      const nullable = col.isRequired ? 'NOT NULL' : 'NULL'
      return `  ${col.columnName} ${pgType(col.columnType, col.javaType)} ${nullable}${comment}`
    })

  const content = `-- ${table.tableComment || table.tableName}
CREATE TABLE IF NOT EXISTS ${table.tableName} (
${lines.join(',\n')}
);

COMMENT ON TABLE ${table.tableName} IS '${table.tableComment || table.functionName}';
`
  return {
    name: `${table.tableName}.sql`,
    path: `docs/generated/${table.tableName}-create.sql`,
    language: 'sql',
    content
  }
}

function generateMenuSql(table: GenTable): CodegenFile {
  const parent = table.parentMenuId || 'NULL'
  const content = `-- ${table.functionName} 菜单
INSERT INTO sys_navigation (id, parent_id, name, type, sort, path, icon, permission, visible)
VALUES (
  gen_random_uuid(),
  ${parent === 'NULL' ? 'NULL' : `'${parent}'`},
  '${table.functionName}',
  'ROUTE',
  99,
  '/${table.moduleName}/${table.businessName}',
  'DocumentTextOutline',
  '${table.moduleName}:${table.businessName}:list',
  true
);
`
  return {
    name: 'menu.sql',
    path: `docs/generated/${table.tableName}-menu.sql`,
    language: 'sql',
    content
  }
}

function generateRouteSnippet(table: GenTable): CodegenFile {
  const content = `// 在 platform-web/src/router/dynamic.ts 的 knownViews 中追加：
'/${table.moduleName}/${table.businessName}': () => import('@/views/${table.moduleName}/${table.className}View.vue'),
`
  return {
    name: 'route.ts.snippet',
    path: `docs/generated/${table.tableName}-route.ts.snippet`,
    language: 'typescript',
    content
  }
}

function generateReadme(table: GenTable): CodegenFile {
  const content = `# ${table.functionName} 脚手架说明

## 生成配置
- 表名：\`${table.tableName}\`
- 实体：\`${table.className}\`
- 模块：\`${table.moduleName}\`
- 包名：\`${table.packageName}\`
- 预设：\`${table.preset}\`
- 父菜单：\`${table.parentMenuId || '未设置'}\`

## 推荐落地步骤
1. 解压 ZIP，将 Java 文件复制到 \`platform-backend/platform-core\` 对应包路径
2. 将 \`${table.businessName}.ts\` 放入 \`platform-web/src/api/\`
3. 将 \`${table.className}View.vue\` 放入 \`platform-web/src/views/${table.moduleName}/\`
4. 按 \`route.ts.snippet\` 注册动态路由
5. 执行 \`menu.sql\` 或在菜单管理新增路由
6. 重启后端，刷新前端验证分页 CRUD

## 字段清单
${table.columns.map(col => `- \`${col.columnName}\` (${col.columnComment}) — 列表:${col.isList ? 'Y' : 'N'} 表单:${col.isInsert || col.isEdit ? 'Y' : 'N'} 查询:${col.isQuery ? 'Y' : 'N'} 控件:${col.htmlType}${col.dictType ? ` 字典:${col.dictType}` : ''}`).join('\n')}

${table.remark ? `## 备注\n${table.remark}` : ''}
`
  return {
    name: 'README.md',
    path: `docs/generated/${table.tableName}-README.md`,
    language: 'markdown',
    content
  }
}

export function generateCodegenFiles(table: GenTable, preset: GenPreset = table.preset): CodegenFile[] {
  const files: CodegenFile[] = []
  const includeBackend = preset === 'fullstack' || preset === 'backend'
  const includeFrontend = preset === 'fullstack' || preset === 'frontend'
  const includeApiOnly = preset === 'api-only'

  if (includeBackend) {
    files.push(generateEntity(table), generateMapper(table), generateService(table), generateController(table), generateCreateTableSql(table))
  }
  if (includeFrontend) {
    files.push(generateApiTs(table), generateVuePage(table))
  }
  if (includeApiOnly) {
    files.push(generateApiTs(table))
  }
  files.push(generateMenuSql(table), generateRouteSnippet(table), generateReadme(table))
  return files
}

export function buildScaffoldChecklist(table: GenTable, filePaths: string[]) {
  return [
    { step: 1, title: '解压并复制后端代码', detail: `将 Entity / Mapper / Service / Controller 放入 ${table.packageName.replace(/\./g, '/')}` },
    { step: 2, title: '复制前端 API', detail: `将 ${table.businessName}.ts 放入 platform-web/src/api/` },
    { step: 3, title: '复制页面组件', detail: `将 ${table.className}View.vue 放入 platform-web/src/views/${table.moduleName}/` },
    { step: 4, title: '注册路由', detail: `按 route.ts.snippet 更新 router/dynamic.ts` },
    { step: 5, title: '配置菜单权限', detail: `执行 menu.sql 或在菜单管理新增「${table.functionName}」` },
    { step: 6, title: '联调验证', detail: `共 ${filePaths.length} 个文件，重启后端后访问 /${table.moduleName}/${table.businessName}` }
  ]
}

export function languageFromFileName(name: string) {
  if (name.endsWith('.java')) return 'java'
  if (name.endsWith('.ts')) return 'typescript'
  if (name.endsWith('.vue')) return 'html'
  if (name.endsWith('.sql')) return 'sql'
  if (name.endsWith('.md')) return 'markdown'
  return 'text'
}

export { JAVA_TYPE_OPTIONS }
