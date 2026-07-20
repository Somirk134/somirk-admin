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
  managedServers: Array<{
    id: string
    name: string
    host: string
    port: number
    username: string
    authType: number
    password?: string
    privateKey?: string
    passphrase?: string
    description?: string
    status: number
    sort: number
    lastConnectTime?: string | null
    createdAt?: string
  }>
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
    managedServers: [],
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

export function dashboardOverview() {
  return {
    stats: dashboardStats(),
    system: {
      siteName: 'Somirk Admin',
      siteDescription: '个人开发者后台脚手架，集成 RBAC、系统配置、文件存储、监控日志等常用能力。',
      frontendVersion: '0.2.1',
      backendVersion: '0.2.1',
      frontendFramework: 'Vue 3 + Naive UI',
      backendFramework: 'Spring Boot 3',
      javaVersion: '21',
      springBootVersion: '3.5.0',
      repositoryUrl: 'https://gitee.com/lancemorii-git/somirk-admin.git',
      contactWechat: '15035267995',
      contactEmail: '15035267995@163.com',
      copyright: '© Somirk',
      authorName: 'Somirk',
      authorBio: '开源作者全栈开发，专注于后台管理系统的开发与优化。',
      authorAvatarUrl: '/author-avatar.png',
      databaseLabel: 'MySQL 8.0',
      cacheLabel: 'Redis'
    },
    changelog: [
      {
        version: 'v0.2.1',
        date: '2026-07-20',
        type: 'success',
        changes: [
          '服务器管理：SSH 主机 CRUD、连接测试与 Web 终端',
          'SQL 监控：接入 Druid 控制台（慢 SQL / 连接池）',
          '首页四宫格布局与用户审核操作优化'
        ]
      },
      {
        version: 'v0.2.0',
        date: '2026-07-20',
        type: 'success',
        changes: [
          '全局接口加密与共享 AES 密钥',
          '滑块验证码登录与安全配置优化',
          '文件存储配置接入上传链路'
        ]
      },
      {
        version: 'v0.1.0',
        date: '2026-07-01',
        type: 'info',
        changes: [
          'Somirk Admin 脚手架首发',
          '系统管理、配置分组与监控模块',
          'Vue 3 + Spring Boot 前后端分离'
        ]
      }
    ]
  }
}
