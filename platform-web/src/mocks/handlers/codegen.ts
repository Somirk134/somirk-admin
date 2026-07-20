import type { GenTable } from '@/api/codegen'
import { buildImportDefaults, buildScaffoldChecklist, generateCodegenFiles, generateCreateTableSql } from '@/utils/codegen-templates'
import { getDb } from '../db'
import { nextId } from '../ids'

function requireAuth() {
  if (!getDb().authenticated) throw new Error('未登录')
}

function parseBody(init?: RequestInit) {
  if (!init?.body) return undefined
  return JSON.parse(String(init.body))
}

function now() {
  return new Date().toISOString().slice(0, 19).replace('T', ' ')
}

function paginate<T>(items: T[], page = 1, pageSize = 10) {
  const start = (page - 1) * pageSize
  return {
    records: items.slice(start, start + pageSize),
    total: items.length
  }
}

function findImported(id: string) {
  const db = getDb()
  const table = db.codegenImported.find(item => item.id === id)
  if (!table) throw new Error('生成配置不存在')
  return table
}

function importedTableNames() {
  return new Set(getDb().codegenImported.map(item => item.tableName))
}

export function handleCodegen(method: string, path: string, init?: RequestInit) {
  requireAuth()
  const db = getDb()
  const body = parseBody(init)
  const query = new URL(path, 'http://local').searchParams

  if (path === '/api/v1/codegen/db-tables' && method === 'GET') {
    const page = Number(query.get('page') ?? 1)
    const pageSize = Number(query.get('pageSize') ?? 10)
    const tableName = (query.get('tableName') ?? '').trim().toLowerCase()
    const imported = importedTableNames()
    const tables = db.codegenTables.filter(item => {
      if (imported.has(item.tableName)) return false
      if (!tableName) return true
      return item.tableName.toLowerCase().includes(tableName) || item.tableComment.includes(tableName)
    })
    return paginate(tables, page, pageSize)
  }

  if (path === '/api/v1/codegen/page' && method === 'GET') {
    const page = Number(query.get('page') ?? 1)
    const pageSize = Number(query.get('pageSize') ?? 10)
    const tableName = (query.get('tableName') ?? '').trim().toLowerCase()
    const tables = db.codegenImported.filter(item => !tableName || item.tableName.toLowerCase().includes(tableName) || item.tableComment.includes(tableName))
    return paginate(tables, page, pageSize)
  }

  const getMatch = path.match(/^\/api\/v1\/codegen\/([^/]+)$/)
  if (getMatch && method === 'GET' && getMatch[1] !== 'page') {
    return findImported(getMatch[1])
  }

  if (getMatch && method === 'PUT') {
    const table = findImported(getMatch[1])
    Object.assign(table, body, { updateTime: now() })
    return null
  }

  if (getMatch && method === 'DELETE') {
    const ids = getMatch[1].split(',').filter(Boolean)
    db.codegenImported = db.codegenImported.filter(item => !ids.includes(item.id))
    return null
  }

  if (path === '/api/v1/codegen/import' && method === 'POST') {
    const names: string[] = body?.tables ?? []
    let count = 0
    names.forEach(name => {
      const source = db.codegenTables.find(item => item.tableName === name)
      if (!source || importedTableNames().has(name)) return
      const defaults = buildImportDefaults(source.tableName, source.tableComment, source.columns, db.session?.user.displayName ?? 'Somirk')
      db.codegenImported.push({
        id: nextId('gen'),
        createTime: now(),
        updateTime: now(),
        ...defaults
      } as GenTable)
      count += 1
    })
    return count
  }

  const syncMatch = path.match(/^\/api\/v1\/codegen\/sync\/([^/]+)$/)
  if (syncMatch && method === 'POST') {
    const table = findImported(syncMatch[1])
    const source = db.codegenTables.find(item => item.tableName === table.tableName)
    if (!source) throw new Error('源数据表不存在')
    const defaults = buildImportDefaults(source.tableName, source.tableComment, source.columns, table.author)
    table.columns = defaults.columns
    table.updateTime = now()
    return null
  }

  const previewMatch = path.match(/^\/api\/v1\/codegen\/preview\/([^/]+)$/)
  if (previewMatch && method === 'GET') {
    const table = findImported(previewMatch[1])
    return { files: generateCodegenFiles(table) }
  }

  const ddlMatch = path.match(/^\/api\/v1\/codegen\/ddl\/([^/]+)$/)
  if (ddlMatch && method === 'GET') {
    const table = findImported(ddlMatch[1])
    return { file: generateCreateTableSql(table) }
  }

  const generateMatch = path.match(/^\/api\/v1\/codegen\/generate\/([^/]+)$/)
  if (generateMatch && method === 'POST') {
    const table = findImported(generateMatch[1])
    const files = generateCodegenFiles(table)
    const paths = files.map(file => file.path)
    return {
      files: paths,
      checklist: buildScaffoldChecklist(table, paths),
      message: body?.mode === 'download'
        ? '代码 ZIP 已准备完成，请下载后按 README 落地'
        : '脚手架清单已生成，请按步骤将文件复制到项目中'
    }
  }

  if (path === '/api/v1/codegen/download' && method === 'POST') {
    const ids: string[] = body?.ids ?? []
    const files = ids.flatMap(id => generateCodegenFiles(findImported(id)))
    return { files }
  }

  return undefined
}
