import { api } from './client'

export type GenPreset = 'fullstack' | 'backend' | 'frontend' | 'api-only'
export type FormLayout = 'vertical' | 'grid'
export type GenType = 'crud' | 'tree'
export type QueryType = 'EQ' | 'NE' | 'GT' | 'LT' | 'LIKE' | 'BETWEEN'
export type HtmlType = 'input' | 'textarea' | 'select' | 'radio' | 'checkbox' | 'datetime' | 'switch' | 'editor' | 'imageUpload' | 'fileUpload'

export interface GenColumn {
  id?: string
  columnName: string
  columnComment: string
  columnType: string
  javaType: string
  javaField: string
  isPk: 0 | 1
  isIncrement: 0 | 1
  isRequired: 0 | 1
  isInsert: 0 | 1
  isEdit: 0 | 1
  isList: 0 | 1
  isQuery: 0 | 1
  queryType: QueryType
  htmlType: HtmlType
  dictType?: string
  sort: number
}

export interface GenTable {
  id: string
  tableName: string
  tableComment: string
  className: string
  moduleName: string
  businessName: string
  functionName: string
  packageName: string
  author: string
  preset: GenPreset
  formLayout: FormLayout
  genType?: GenType
  parentMenuId?: string
  genPath?: string
  remark?: string
  createTime: string
  updateTime?: string
  columns: GenColumn[]
}

export interface DatabaseTable {
  tableName: string
  tableComment: string
  createTime?: string
}

export interface PageResult<T> {
  records: T[]
  total: number
}

export interface CodegenFile {
  name: string
  path: string
  language: string
  content: string
}

export interface GenerateResult {
  files: string[]
  checklist: Array<{ step: number; title: string; detail: string }>
  message: string
}

export const codegenApi = {
  dbTables: (params: { page?: number; pageSize?: number; tableName?: string }) => {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
    })
    const qs = search.toString()
    return api<PageResult<DatabaseTable>>(`/api/v1/codegen/db-tables${qs ? `?${qs}` : ''}`)
  },
  page: (params: { page?: number; pageSize?: number; tableName?: string }) => {
    const search = new URLSearchParams()
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
    })
    const qs = search.toString()
    return api<PageResult<GenTable>>(`/api/v1/codegen/page${qs ? `?${qs}` : ''}`)
  },
  get: (id: string) => api<GenTable>(`/api/v1/codegen/${id}`),
  update: (id: string, body: Partial<GenTable>) => api<void>(`/api/v1/codegen/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  }),
  remove: (ids: string[]) => api<void>(`/api/v1/codegen/${ids.join(',')}`, { method: 'DELETE' }),
  import: (tables: string[]) => api<number>('/api/v1/codegen/import', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ tables })
  }),
  sync: (id: string) => api<void>(`/api/v1/codegen/sync/${id}`, { method: 'POST' }),
  ddl: (id: string) => api<{ file: CodegenFile }>(`/api/v1/codegen/ddl/${id}`),
  preview: (id: string) => api<{ files: CodegenFile[] }>(`/api/v1/codegen/preview/${id}`),
  generate: (id: string, mode: 'scaffold' | 'download') => api<GenerateResult>(`/api/v1/codegen/generate/${id}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ mode })
  }),
  downloadBatch: (ids: string[]) => api<{ files: CodegenFile[] }>('/api/v1/codegen/download', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ids })
  })
}
