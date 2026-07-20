import {
  ALL_PERMISSIONS,
  defaultConfigGroups,
  defaultProfile,
  defaultSession,
  navigationTree,
  seedApiAccessRecords,
  seedCacheKeys,
  seedCacheValues,
  seedChatGroupMessages,
  seedChatGroups,
  seedChatMessages,
  seedChatUsers,
  seedCodegenImported,
  seedCodegenTables,
  seedConfigs,
  seedDepts,
  seedDictData,
  seedDictTypes,
  seedFileConfigs,
  seedFileGroups,
  seedFiles,
  seedJobLogs,
  seedJobs,
  seedLoginLogItems,
  seedLoginLogs,
  seedNoticeSendLogs,
  seedNotices,
  seedOnlineUsers,
  seedOperLogItems,
  seedOperLogs,
  seedPosts,
  seedRoles,
  seedServerInfo,
  seedUsers,
  type ConfigGroup,
  type FileConfig,
  type MockFileItem,
  type NoticeItem,
  type SystemPost
} from './seed'
import type { NavigationItem } from '@/types/navigation'
import type { Session } from '@/stores/session'
import type {
  DictData,
  DictType,
  LoginLog,
  OperLog,
  SystemConfig,
  SystemDept,
  SystemRole,
  SystemUser
} from '@/api/system'
import type { UserProfile } from '@/api/profile'
import { buildImportDefaults } from '@/utils/codegen-templates'

function buildDemoCodegenImported() {
  if (seedCodegenImported.length > 0) return clone(seedCodegenImported)
  const source = seedCodegenTables.find(item => item.tableName === 'sys_post')
  if (!source) return []
  return [{
    id: 'gen-demo-post',
    createTime: '2026-01-08 10:00:00',
    updateTime: '2026-01-08 10:00:00',
    ...buildImportDefaults(source.tableName, source.tableComment, source.columns)
  }]
}
export interface MockDb {
  authenticated: boolean
  session: Session | null
  navigation: NavigationItem[]
  users: SystemUser[]
  roles: SystemRole[]
  depts: SystemDept[]
  posts: SystemPost[]
  dictTypes: DictType[]
  dictData: DictData[]
  configs: SystemConfig[]
  operLogs: OperLog[]
  loginLogs: LoginLog[]
  operLogItems: typeof seedOperLogItems
  loginLogItems: typeof seedLoginLogItems
  onlineUsers: typeof seedOnlineUsers
  jobs: typeof seedJobs
  jobLogs: typeof seedJobLogs
  cacheKeys: typeof seedCacheKeys
  cacheValues: typeof seedCacheValues
  serverInfo: typeof seedServerInfo
  apiAccessRecords: typeof seedApiAccessRecords
  fileGroups: typeof seedFileGroups
  codegenTables: typeof seedCodegenTables
  codegenImported: typeof seedCodegenImported
  profile: UserProfile
  configGroups: ConfigGroup[]
  fileConfigs: FileConfig[]
  files: MockFileItem[]
  notices: NoticeItem[]
  noticeSendLogs: typeof seedNoticeSendLogs
  chatUsers: typeof seedChatUsers
  chatMessages: typeof seedChatMessages
  chatGroups: typeof seedChatGroups
  chatGroupMessages: typeof seedChatGroupMessages
  smsLogs: Array<{ id: string; phone: string; content: string; status: number; createTime: string; provider: string; resultMsg: string }>
}

function clone<T>(value: T): T {
  return JSON.parse(JSON.stringify(value)) as T
}

export function createDb(): MockDb {
  return {
    authenticated: false,
    session: null,
    navigation: clone(navigationTree),
    users: clone(seedUsers),
    roles: clone(seedRoles),
    depts: clone(seedDepts),
    posts: clone(seedPosts),
    dictTypes: clone(seedDictTypes),
    dictData: clone(seedDictData),
    configs: clone(seedConfigs),
    operLogs: clone(seedOperLogs),
    loginLogs: clone(seedLoginLogs),
    operLogItems: clone(seedOperLogItems),
    loginLogItems: clone(seedLoginLogItems),
    onlineUsers: clone(seedOnlineUsers),
    jobs: clone(seedJobs),
    jobLogs: clone(seedJobLogs),
    cacheKeys: clone(seedCacheKeys),
    cacheValues: clone(seedCacheValues),
    serverInfo: clone(seedServerInfo),
    apiAccessRecords: clone(seedApiAccessRecords),
    fileGroups: clone(seedFileGroups),
    codegenTables: clone(seedCodegenTables),
    codegenImported: buildDemoCodegenImported(),
    profile: clone(defaultProfile),
    configGroups: clone(defaultConfigGroups),
    fileConfigs: clone(seedFileConfigs),
    files: clone(seedFiles),
    notices: clone(seedNotices),
    noticeSendLogs: clone(seedNoticeSendLogs),
    chatUsers: clone(seedChatUsers),
    chatMessages: clone(seedChatMessages),
    chatGroups: clone(seedChatGroups),
    chatGroupMessages: clone(seedChatGroupMessages),
    smsLogs: []
  }
}

let db = createDb()

export function getDb() {
  return db
}

export function resetDb() {
  db = createDb()
}

export function setAuthenticated(value: boolean) {
  db.authenticated = value
  db.session = value ? clone(defaultSession) : null
}

export function isAuthenticated() {
  return db.authenticated
}

export function countMenus(items: NavigationItem[]): number {
  return items.reduce((sum, item) => sum + (item.type === 'ROUTE' ? 1 : 0) + countMenus(item.children), 0)
}

export function dashboardStats() {
  return {
    userCount: db.users.length,
    roleCount: db.roles.length,
    menuCount: countMenus(db.navigation),
    permissionCount: ALL_PERMISSIONS.length
  }
}
