import type { NavigationItem } from '@/types/navigation'
import type { PermissionGrant } from '@/types/permission'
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

export interface SystemPost {
  id: string
  code: string
  name: string
  sort: number
  status: string
}

export interface ConfigGroup {
  groupCode: string
  groupName: string
  configValue: string
}

export interface FileConfig {
  id: string
  name: string
  storageType: string
  master: boolean
  endpoint: string
  bucket: string
  accessKey: string
  secretKey: string
  region: string
  domain: string
  remark: string
}

export interface MockFileItem {
  id: string
  name: string
  url: string
  size: number
  storageType: string
  createdAt: string
  groupId?: string
  mimeType?: string
}

export interface NoticeItem {
  id: string
  title: string
  content: string
  noticeType: number
  channels?: string[]
  targetType?: number
  targetIds?: string[]
  status: number
  createName?: string
  createTime?: string
}

export interface NoticeSendLogItem {
  id: string
  noticeId: string
  channel: string
  status: number
  targetCount: number
  successCount: number
  errorMsg?: string
  sendTime: string
}

export interface ChatUserItem {
  id: string
  username: string
  nickname: string
  avatar?: string
  lastMessage?: string
  lastMessageTime?: string
  isBlocked?: boolean
}

export interface ChatMessageItem {
  id: string
  senderId: string
  senderName?: string
  senderAvatar?: string
  receiverId: string
  content: string
  msgType: number
  sendTime: string
}

export interface ChatGroupItem {
  id: string
  name: string
  ownerId: string
  ownerName?: string
  memberCount: number
  memberIds: string[]
  lastMessage?: string
  lastMessageTime?: string
}

export interface ChatGroupMessageItem {
  id: string
  groupId: string
  senderId: string
  senderName?: string
  senderAvatar?: string
  content: string
  msgType: number
  sendTime: string
}

export const ALL_PERMISSIONS = [
  'system:user:list', 'system:user:add', 'system:user:edit', 'system:user:delete',
  'system:role:list', 'system:role:add', 'system:role:edit', 'system:role:delete',
  'system:menu:list', 'system:menu:add', 'system:menu:edit', 'system:menu:delete',
  'system:dept:list', 'system:dept:add', 'system:dept:edit', 'system:dept:delete',
  'system:post:list', 'system:post:add', 'system:post:edit', 'system:post:delete',
  'system:dict:list', 'system:dict:add', 'system:dict:edit', 'system:dict:delete',
  'system:config:list', 'system:config:add', 'system:config:edit', 'system:config:delete',
  'system:settings:view', 'system:settings:edit',
  'system:fileconfig:list', 'system:fileconfig:edit',
  'system:file:list', 'system:file:upload', 'system:file:delete',
  'system:operlog:list', 'system:operlog:delete',
  'system:loginlog:list', 'system:loginlog:delete',
  'monitor:online:list', 'monitor:online:kick',
  'monitor:job:list', 'monitor:job:add', 'monitor:job:edit', 'monitor:job:delete', 'monitor:job:run',
  'monitor:cache:view', 'monitor:server:view', 'monitor:api:view',
  'monitor:server-manager:list', 'monitor:server-manager:add', 'monitor:server-manager:edit',
  'monitor:server-manager:delete', 'monitor:server-manager:test', 'monitor:server-manager:connect',
  'monitor:druid:list',
  'message:notice:list', 'message:notice:add', 'message:notice:edit', 'message:notice:delete',
  'message:chat:view',
  'dev:codegen:view',
  'dev:codegen:import',
  'dev:codegen:edit',
  'dev:codegen:remove',
  'dev:codegen:preview',
  'dev:codegen:generate'
]

const grants: PermissionGrant[] = ALL_PERMISSIONS.map(code => ({ code, type: 'ACTION' as const }))

function nav(
  id: string,
  parentId: string | null,
  name: string,
  type: string,
  sort: number,
  path: string | null = null,
  icon: string | null = null,
  permission: string | null = null,
  children: NavigationItem[] = []
): NavigationItem {
  return { id, parentId, name, path, icon, permission, type, sort, visible: true, source: 'PLATFORM', children }
}

export const navigationTree: NavigationItem[] = [
  nav('nav-dashboard', null, '首页', 'ROUTE', 1, '/', 'HomeOutline', null),
  nav('nav-system', null, '系统管理', 'DIR', 10, null, 'SettingsOutline', null, [
    nav('nav-user', 'nav-system', '用户管理', 'ROUTE', 11, '/system/user', 'PersonOutline', 'system:user:list'),
    nav('nav-role', 'nav-system', '角色管理', 'ROUTE', 12, '/system/role', 'PeopleOutline', 'system:role:list'),
    nav('nav-menu', 'nav-system', '菜单管理', 'ROUTE', 13, '/system/menu', 'MenuOutline', 'system:menu:list'),
    nav('nav-dict', 'nav-system', '字典管理', 'ROUTE', 14, '/system/dict', 'BookOutline', 'system:dict:list'),
    nav('nav-settings', 'nav-system', '系统配置', 'ROUTE', 15, '/system/settings', 'OptionsOutline', 'system:settings:view')
  ]),
  nav('nav-log', null, '系统日志', 'DIR', 20, null, 'DocumentTextOutline', null, [
    nav('nav-oper-log', 'nav-log', '操作日志', 'ROUTE', 21, '/log/operlog', 'ListOutline', 'system:operlog:list'),
    nav('nav-login-log', 'nav-log', '登录日志', 'ROUTE', 22, '/log/loginlog', 'LogInOutline', 'system:loginlog:list')
  ]),
  nav('nav-monitor', null, '系统监控', 'DIR', 30, null, 'PulseOutline', null, [
    nav('nav-online', 'nav-monitor', '在线用户', 'ROUTE', 31, '/monitor/online', 'PeopleCircleOutline', 'monitor:online:list'),
    nav('nav-job', 'nav-monitor', '定时任务', 'ROUTE', 32, '/monitor/job', 'TimerOutline', 'monitor:job:list'),
    nav('nav-cache', 'nav-monitor', '缓存监控', 'ROUTE', 33, '/monitor/cache', 'LayersOutline', 'monitor:cache:view'),
    nav('nav-server', 'nav-monitor', '服务监控', 'ROUTE', 34, '/monitor/server', 'HardwareChipOutline', 'monitor:server:view'),
    nav('nav-api', 'nav-monitor', 'API访问统计', 'ROUTE', 35, '/monitor/api-access', 'AnalyticsOutline', 'monitor:api:view'),
    nav('nav-server-manager', 'nav-monitor', '服务器管理', 'ROUTE', 36, '/monitor/server-manager', 'ServerOutline', 'monitor:server-manager:list'),
    nav('nav-druid', 'nav-monitor', 'SQL监控', 'ROUTE', 37, '/monitor/druid', 'PieChartOutline', 'monitor:druid:list')
  ]),
  nav('nav-file', null, '文件管理', 'DIR', 40, null, 'FolderOpenOutline', null, [
    nav('nav-file-list', 'nav-file', '文件列表', 'ROUTE', 41, '/file/list', 'DocumentsOutline', 'system:file:list')
  ]),
  nav('nav-message', null, '消息中心', 'DIR', 50, null, 'NotificationsOutline', null, [
    nav('nav-notice', 'nav-message', '系统通知', 'ROUTE', 51, '/message/notice', 'MegaphoneOutline', 'message:notice:list'),
    nav('nav-chat', 'nav-message', '即时聊天', 'ROUTE', 52, '/message/chat', 'ChatbubbleOutline', 'message:chat:view')
  ]),
  nav('nav-dev', null, '开发工具', 'DIR', 90, null, 'HammerOutline', null, [
    nav('nav-codegen', 'nav-dev', '代码生成', 'ROUTE', 91, '/tool/gen', 'CodeSlashOutline', 'dev:codegen:view')
  ])
]

export const seedUsers: SystemUser[] = [
  { id: 'u-1', username: 'admin', displayName: '超级管理员', email: 'admin@somirk.dev', phone: '13800000001', gender: 0, status: 'ACTIVE', isQuit: false, deptId: null, deptName: '', roleIds: ['r-1'], createdAt: '2026-01-01 10:00:00' },
  { id: 'u-2', username: 'demo', displayName: '演示用户', email: 'demo@somirk.dev', phone: '13800000002', gender: 0, status: 'ACTIVE', isQuit: false, deptId: null, deptName: '', roleIds: ['r-2'], createdAt: '2026-03-12 14:20:00' },
  { id: 'u-3', username: 'keevi', displayName: 'keevi', email: '', phone: '', gender: 0, status: 'PENDING', isQuit: false, deptId: null, deptName: '', roleIds: ['r-2'], createdAt: '2026-07-20 09:21:51' },
  { id: 'u-4', username: 'Adam', displayName: 'Adam', email: '', phone: '', gender: 0, status: 'PENDING', isQuit: false, deptId: null, deptName: '', roleIds: ['r-2'], createdAt: '2026-07-20 09:22:10' }
]

export const seedRoles: SystemRole[] = [
  { id: 'r-1', code: 'admin', name: '超级管理员', builtIn: true, memberCount: 1, permissionCodes: [...ALL_PERMISSIONS], dataScope: 'ALL', sort: 1, status: 'ACTIVE', remark: '系统内置角色', createdAt: '2026-01-01 10:00:00' },
  { id: 'r-2', code: 'user', name: '普通用户', builtIn: false, memberCount: 1, permissionCodes: ['system:user:list'], dataScope: 'SELF', sort: 2, status: 'ACTIVE', remark: '只读演示账号', createdAt: '2026-03-12 14:20:00' }
]

export const seedDepts: SystemDept[] = [
  { id: 'd-1', parentId: null, name: '总部', sort: 1, status: 'ACTIVE' },
  { id: 'd-2', parentId: 'd-1', name: '研发部', sort: 2, status: 'ACTIVE' },
  { id: 'd-3', parentId: 'd-1', name: '运营部', sort: 3, status: 'ACTIVE' }
]

export const seedPosts: SystemPost[] = [
  { id: 'p-1', code: 'ceo', name: '负责人', sort: 1, status: 'ACTIVE' },
  { id: 'p-2', code: 'dev', name: '开发工程师', sort: 2, status: 'ACTIVE' }
]

export const seedDictTypes: DictType[] = [
  { id: 'dt-1', code: 'sys_status', name: '系统状态', status: 'ACTIVE', remark: null }
]

export const seedDictData: DictData[] = [
  { id: 'dd-1', typeCode: 'sys_status', label: '正常', value: 'ACTIVE', sort: 1, status: 'ACTIVE', remark: null },
  { id: 'dd-2', typeCode: 'sys_status', label: '停用', value: 'INACTIVE', sort: 2, status: 'ACTIVE', remark: null }
]

export const seedConfigs: SystemConfig[] = [
  { id: 'c-1', configKey: 'app.name', configValue: 'Somirk Admin', name: '应用名称', remark: null }
]

export const seedOperLogs: OperLog[] = [
  { id: 'ol-1', userId: 'u-1', username: 'admin', module: '用户管理', action: '查询', requestMethod: 'GET', requestUri: '/api/v1/system/users', ip: '127.0.0.1', status: 'SUCCESS', errorMsg: null, durationMs: 12, createdAt: '2026-07-20T09:00:00' }
]

export const seedOperLogItems = [
  { id: 'ol-1', title: '用户管理', businessType: 4, requestMethod: 'GET', operName: 'admin', operIp: '127.0.0.1', operUrl: '/api/v1/system/users', method: 'com.somirk.modules.user.UserController.list()', operParam: '{"page":1,"pageSize":10}', jsonResult: '{"code":0,"data":{"total":2}}', status: 0, errorMsg: null, costTime: 12, operTime: '2026-07-20 09:00:00' },
  { id: 'ol-2', title: '角色管理', businessType: 4, requestMethod: 'GET', operName: 'admin', operIp: '127.0.0.1', operUrl: '/api/v1/system/roles', method: 'com.somirk.modules.role.RoleController.list()', operParam: '{}', jsonResult: '{"code":0,"data":[]}', status: 0, errorMsg: null, costTime: 18, operTime: '2026-07-20 09:02:11' },
  { id: 'ol-3', title: '用户管理', businessType: 2, requestMethod: 'PUT', operName: 'admin', operIp: '112.117.59.92', operUrl: '/api/v1/system/users/u-2', method: 'com.somirk.modules.user.UserController.update()', operParam: '{"displayName":"演示用户"}', jsonResult: '{"code":0}', status: 0, errorMsg: null, costTime: 45, operTime: '2026-07-20 09:05:33' },
  { id: 'ol-4', title: '文件管理', businessType: 5, requestMethod: 'POST', operName: 'admin', operIp: '112.117.59.92', operUrl: '/api/v1/files/upload', method: 'com.somirk.modules.file.FileController.upload()', operParam: '{"fileName":"logo.png"}', jsonResult: '{"code":0,"data":{"url":"https://picsum.photos/200"}}', status: 0, errorMsg: null, costTime: 866, operTime: '2026-07-20 09:08:02' },
  { id: 'ol-5', title: '系统配置', businessType: 2, requestMethod: 'PUT', operName: 'demo', operIp: '192.168.1.8', operUrl: '/api/v1/config-groups/system', method: 'com.somirk.modules.config.ConfigController.save()', operParam: '{"siteName":"Somirk Studio"}', jsonResult: '{"code":0}', status: 1, errorMsg: '权限不足', costTime: 6, operTime: '2026-07-20 09:10:44' }
]

export const seedLoginLogs: LoginLog[] = [
  { id: 'll-1', username: 'admin', ip: '127.0.0.1', status: 'SUCCESS', message: '登录成功', createdAt: '2026-07-20T09:00:00' }
]

export const seedLoginLogItems = [
  { id: 'll-1', username: 'admin', operIp: '127.0.0.1', loginLocation: '本地', browser: 'Chrome 138', os: 'Windows 11', status: 0, msg: '登录成功', loginTime: '2026-07-20 09:00:00' },
  { id: 'll-2', username: 'demo', operIp: '192.168.1.8', loginLocation: '云南昆明', browser: 'Edge 138', os: 'Windows 10', status: 0, msg: '登录成功', loginTime: '2026-07-20 08:30:00' },
  { id: 'll-3', username: 'guest', operIp: '10.0.0.12', loginLocation: '内网', browser: 'Firefox 141', os: 'macOS 15', status: 1, msg: '用户不存在', loginTime: '2026-07-20 08:12:00' },
  { id: 'll-4', username: 'admin', operIp: '112.117.59.92', loginLocation: '云南昆明', browser: 'Chrome 138', os: 'Windows 11', status: 0, msg: '登录成功', loginTime: '2026-07-19 22:18:00' }
]

export const seedOnlineUsers = [
  {
    tokenId: 'tok-admin-001',
    tokenValue: 'tok-admin-001',
    loginName: 'admin',
    deptName: '-',
    ipaddr: '127.0.0.1',
    loginLocation: '本地',
    browser: 'Chrome 138',
    os: 'Windows 11',
    status: 1,
    loginTime: '2026-07-20 09:00:00',
    lastAccessTime: '2026-07-20 12:30:15'
  },
  {
    tokenId: 'tok-demo-002',
    tokenValue: 'tok-demo-002',
    loginName: 'demo',
    deptName: '-',
    ipaddr: '192.168.1.8',
    loginLocation: '云南昆明',
    browser: 'Edge 138',
    os: 'Windows 10',
    status: 1,
    loginTime: '2026-07-20 08:30:00',
    lastAccessTime: '2026-07-20 12:28:42'
  }
]

export const seedJobs = [
  {
    id: 'job-1',
    jobName: '清理临时文件',
    jobGroup: 'DEFAULT',
    invokeTarget: 'cleanupTask.run()',
    cronExpression: '0 0 2 * * ?',
    misfirePolicy: 3,
    concurrent: 1,
    status: 1,
    remark: '每日凌晨清理临时目录',
    createTime: '2026-07-01 10:00:00'
  },
  {
    id: 'job-2',
    jobName: '同步站点配置',
    jobGroup: 'DEFAULT',
    invokeTarget: 'siteConfigTask.refresh()',
    cronExpression: '0 */30 * * * ?',
    misfirePolicy: 3,
    concurrent: 1,
    status: 1,
    remark: '每 30 分钟刷新配置缓存',
    createTime: '2026-07-01 10:00:00'
  },
  {
    id: 'job-3',
    jobName: '清理操作日志',
    jobGroup: 'SYSTEM',
    invokeTarget: 'logCleanupTask.cleanOperLog()',
    cronExpression: '0 0 3 * * ?',
    misfirePolicy: 2,
    concurrent: 1,
    status: 0,
    remark: '保留近 90 天操作日志',
    createTime: '2026-07-05 14:20:00'
  }
]

export const seedJobLogs = [
  { id: 'jl-1', jobName: '清理临时文件', jobGroup: 'DEFAULT', invokeTarget: 'cleanupTask.run()', jobMessage: '执行成功', status: 0, exceptionInfo: '', startTime: '2026-07-20 02:00:01', stopTime: '2026-07-20 02:00:03' },
  { id: 'jl-2', jobName: '同步站点配置', jobGroup: 'DEFAULT', invokeTarget: 'siteConfigTask.refresh()', jobMessage: '执行成功', status: 0, exceptionInfo: '', startTime: '2026-07-20 12:00:00', stopTime: '2026-07-20 12:00:02' },
  { id: 'jl-3', jobName: '同步站点配置', jobGroup: 'DEFAULT', invokeTarget: 'siteConfigTask.refresh()', jobMessage: '执行失败', status: 1, exceptionInfo: 'Connection timeout', startTime: '2026-07-20 11:30:00', stopTime: '2026-07-20 11:30:15' },
  { id: 'jl-4', jobName: '清理操作日志', jobGroup: 'SYSTEM', invokeTarget: 'logCleanupTask.cleanOperLog()', jobMessage: '执行成功', status: 0, exceptionInfo: '', startTime: '2026-07-19 03:00:01', stopTime: '2026-07-19 03:00:08' },
  { id: 'jl-5', jobName: '清理临时文件', jobGroup: 'DEFAULT', invokeTarget: 'cleanupTask.run()', jobMessage: '执行成功', status: 0, exceptionInfo: '', startTime: '2026-07-19 02:00:01', stopTime: '2026-07-19 02:00:02' },
  { id: 'jl-6', jobName: '同步站点配置', jobGroup: 'DEFAULT', invokeTarget: 'siteConfigTask.refresh()', jobMessage: '执行成功', status: 0, exceptionInfo: '', startTime: '2026-07-19 12:00:00', stopTime: '2026-07-19 12:00:01' },
  { id: 'jl-7', jobName: '清理临时文件', jobGroup: 'DEFAULT', invokeTarget: 'cleanupTask.run()', jobMessage: '执行失败', status: 1, exceptionInfo: 'Disk full', startTime: '2026-07-18 02:00:01', stopTime: '2026-07-18 02:00:04' },
  { id: 'jl-8', jobName: '同步站点配置', jobGroup: 'DEFAULT', invokeTarget: 'siteConfigTask.refresh()', jobMessage: '执行成功', status: 0, exceptionInfo: '', startTime: '2026-07-18 12:00:00', stopTime: '2026-07-18 12:00:02' }
]

export const seedJobLogStatistics = {
  totalCount: 128,
  successCount: 120,
  failCount: 8,
  dailyStats: [
    { exec_date: '2026-07-14', success_count: 15, fail_count: 1 },
    { exec_date: '2026-07-15', success_count: 18, fail_count: 0 },
    { exec_date: '2026-07-16', success_count: 17, fail_count: 2 },
    { exec_date: '2026-07-17', success_count: 19, fail_count: 1 },
    { exec_date: '2026-07-18', success_count: 16, fail_count: 2 },
    { exec_date: '2026-07-19', success_count: 18, fail_count: 1 },
    { exec_date: '2026-07-20', success_count: 17, fail_count: 1 }
  ]
}

export const seedCacheKeys = [
  'somirk:session:admin',
  'somirk:session:demo',
  'somirk:config:system',
  'somirk:dict:sys_status',
  'somirk:captcha:abc123',
  'somirk:rate:127.0.0.1'
]

export const seedCacheValues: Record<string, { type: string; value: string; ttl: number }> = {
  'somirk:session:admin': { type: 'hash', value: JSON.stringify({ userId: 1, username: 'admin', roles: ['admin'] }), ttl: 82800 },
  'somirk:session:demo': { type: 'hash', value: JSON.stringify({ userId: 2, username: 'demo', roles: ['demo'] }), ttl: 75600 },
  'somirk:config:system': { type: 'string', value: JSON.stringify({ siteName: 'Somirk Admin', version: '1.0.0' }), ttl: -1 },
  'somirk:dict:sys_status': { type: 'list', value: JSON.stringify([{ label: '正常', value: '0' }, { label: '停用', value: '1' }]), ttl: 43200 },
  'somirk:captcha:abc123': { type: 'string', value: '"8K3F"', ttl: 120 },
  'somirk:rate:127.0.0.1': { type: 'string', value: '"12"', ttl: 60 }
}

export const seedServerInfo = {
  cpu: { name: 'Windows 11', arch: 'amd64', availableProcessors: 8, systemLoadAverage: 0.23 },
  memory: { heapInit: '256 MB', heapUsed: '512 MB', heapMax: '1024 MB', nonHeapUsed: '128 MB' },
  jvm: { name: 'OpenJDK 64-Bit Server VM', version: '17.0.8', startTime: '2026-07-17 06:00:00', uptime: '3天 6小时' },
  sys: { hostName: 'somirk-dev', hostAddress: '127.0.0.1', osName: 'Windows', osVersion: '10.0.26200' },
  disks: [
    { path: 'C:', total: '256 GB', free: '138 GB', usable: '118 GB', usedPercent: '46.09' },
    { path: 'D:', total: '512 GB', free: '311 GB', usable: '201 GB', usedPercent: '39.26' }
  ]
}

export const seedApiAccessRecords = Array.from({ length: 48 }).map((_, index) => {
  const paths = ['/api/v1/system/users', '/api/v1/monitor/online', '/api/v1/files', '/api/v1/notices', '/api/v1/auth/login', '/api/v1/config-groups']
  const methods = ['GET', 'POST', 'PUT', 'DELETE'] as const
  const method = methods[index % 4]
  const success = index % 9 === 0 ? 0 : 1
  return {
    id: `api-${index + 1}`,
    apiPath: paths[index % paths.length],
    method,
    statusCode: success ? 200 : (index % 3 === 0 ? 500 : 400),
    success,
    costTime: 20 + (index * 13) % 300,
    ip: index % 2 === 0 ? '127.0.0.1' : '192.168.1.8',
    userId: (index % 3) + 1,
    startTime: `2026-07-${String(14 + (index % 7)).padStart(2, '0')} ${String(8 + Math.floor(index / 6) % 14).padStart(2, '0')}:${String((index * 7) % 60).padStart(2, '0')}:00`
  }
})

export const seedFileGroups: Array<{ id: string; name: string; fileCount?: number }> = [
  { id: 'image', name: '图片' },
  { id: 'doc', name: '文档' },
  { id: 'fg-test', name: '测试分组' }
]

export const seedCodegenTables = [
  {
    tableName: 'sys_post',
    tableComment: '岗位表',
    createTime: '2026-01-08 10:00:00',
    columns: [
      { columnName: 'id', columnComment: '主键', columnType: 'uuid' },
      { columnName: 'code', columnComment: '岗位编码', columnType: 'varchar(64)' },
      { columnName: 'name', columnComment: '岗位名称', columnType: 'varchar(128)' },
      { columnName: 'sort', columnComment: '排序', columnType: 'int' },
      { columnName: 'status', columnComment: '状态', columnType: 'varchar(24)' },
      { columnName: 'remark', columnComment: '备注', columnType: 'text' },
      { columnName: 'created_at', columnComment: '创建时间', columnType: 'timestamptz' }
    ]
  },
  {
    tableName: 'sys_user',
    tableComment: '用户表',
    createTime: '2026-01-08 10:00:00',
    columns: [
      { columnName: 'id', columnComment: '主键', columnType: 'uuid' },
      { columnName: 'username', columnComment: '用户名', columnType: 'varchar(64)' },
      { columnName: 'display_name', columnComment: '显示名称', columnType: 'varchar(128)' },
      { columnName: 'email', columnComment: '邮箱', columnType: 'varchar(255)' },
      { columnName: 'status', columnComment: '状态', columnType: 'varchar(24)' },
      { columnName: 'created_at', columnComment: '创建时间', columnType: 'timestamptz' }
    ]
  },
  {
    tableName: 'sys_role',
    tableComment: '角色表',
    createTime: '2026-01-08 10:00:00',
    columns: [
      { columnName: 'id', columnComment: '主键', columnType: 'uuid' },
      { columnName: 'code', columnComment: '角色编码', columnType: 'varchar(64)' },
      { columnName: 'name', columnComment: '角色名称', columnType: 'varchar(128)' },
      { columnName: 'status', columnComment: '状态', columnType: 'varchar(24)' },
      { columnName: 'remark', columnComment: '备注', columnType: 'text' }
    ]
  },
  {
    tableName: 'biz_article',
    tableComment: '文章表',
    createTime: '2026-01-08 10:00:00',
    columns: [
      { columnName: 'id', columnComment: '主键', columnType: 'uuid' },
      { columnName: 'title', columnComment: '标题', columnType: 'varchar(255)' },
      { columnName: 'summary', columnComment: '摘要', columnType: 'varchar(500)' },
      { columnName: 'content', columnComment: '内容', columnType: 'text' },
      { columnName: 'status', columnComment: '状态', columnType: 'varchar(24)' },
      { columnName: 'published_at', columnComment: '发布时间', columnType: 'timestamptz' }
    ]
  },
  {
    tableName: 'biz_project',
    tableComment: '项目表',
    createTime: '2026-01-08 10:00:00',
    columns: [
      { columnName: 'id', columnComment: '主键', columnType: 'uuid' },
      { columnName: 'name', columnComment: '项目名称', columnType: 'varchar(128)' },
      { columnName: 'repo_url', columnComment: '仓库地址', columnType: 'varchar(512)' },
      { columnName: 'description', columnComment: '项目描述', columnType: 'text' },
      { columnName: 'status', columnComment: '状态', columnType: 'varchar(24)' }
    ]
  }
]

export const seedCodegenImported: Array<{
  id: string
  tableName: string
  tableComment: string
  className: string
  moduleName: string
  businessName: string
  functionName: string
  packageName: string
  author: string
  preset: 'fullstack' | 'backend' | 'frontend' | 'api-only'
  formLayout: 'vertical' | 'grid'
  genType?: 'crud' | 'tree'
  parentMenuId?: string
  genPath?: string
  remark?: string
  createTime: string
  updateTime?: string
  columns: Array<{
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
    queryType: 'EQ' | 'NE' | 'GT' | 'LT' | 'LIKE' | 'BETWEEN'
    htmlType: 'input' | 'textarea' | 'select' | 'radio' | 'checkbox' | 'datetime' | 'switch' | 'editor' | 'imageUpload' | 'fileUpload'
    dictType?: string
    sort: number
  }>
}> = []

export const defaultProfile: UserProfile = {
  id: 'u-1', username: 'admin', displayName: '超级管理员', email: 'admin@somirk.dev', phone: '', avatar: ''
}

export const defaultSession: Session = {
  authenticated: true,
  user: { id: 'u-1', username: 'admin', displayName: '超级管理员', email: 'admin@somirk.dev', avatar: '' },
  permissions: [...ALL_PERMISSIONS],
  grants
}

export const defaultConfigGroups: ConfigGroup[] = [
  { groupCode: 'system', groupName: '系统配置', configValue: JSON.stringify({ siteName: 'Somirk Admin', siteDescription: '个人开发者后台脚手架', siteLogo: '', copyright: '© Somirk', icp: '', repositoryUrl: 'https://gitee.com/lancemorii-git/somirk-admin.git', contactWechat: '15035267995', contactEmail: '15035267995@163.com', authorName: 'Somirk', authorBio: '开源作者全栈开发，专注于后台管理系统的开发与优化。', authorAvatarUrl: '/author-avatar.png', watermarkEnabled: false, watermarkType: 'username', watermarkCustomText: '', watermarkOpacity: 0.1 }) },
  { groupCode: 'register', groupName: '注册配置', configValue: JSON.stringify({ enabled: true, verifyEmail: false, verifyPhone: false, defaultRole: 'user', needAudit: true }) },
  { groupCode: 'login', groupName: '登录配置', configValue: JSON.stringify({ captchaEnabled: true, captchaType: 'image', maxRetryCount: 5, lockTime: 30, rememberMe: true }) },
  { groupCode: 'password', groupName: '密码配置', configValue: JSON.stringify({ minLength: 6, maxLength: 20, requireUppercase: false, requireLowercase: false, requireNumber: true, requireSpecial: false, expireDays: 0 }) },
  { groupCode: 'email', groupName: '邮件配置', configValue: JSON.stringify({ enabled: false, host: 'smtp.qq.com', port: 465, username: '', password: '', fromName: 'Somirk', ssl: true }) },
  { groupCode: 'emailTemplate', groupName: '邮件模板', configValue: JSON.stringify({ verifyCode: '验证码：{code}', resetPassword: '重置码：{code}', welcome: '欢迎加入 {siteName}' }) },
  { groupCode: 'sms', groupName: '短信配置', configValue: JSON.stringify({ enabled: false, provider: 'aliyun', accessKeyId: '', accessKeySecret: '', signName: '', tencentAppId: '', templateVerifyCode: '', templateResetPassword: '', templateNotice: '' }) },
  { groupCode: 'storage', groupName: '文件存储', configValue: JSON.stringify({ provider: 'local', domain: '', localPath: './uploads', maxSize: 100, allowTypes: 'jpg,jpeg,png,gif,webp,bmp,ico,svg,pdf,doc,docx,xls,xlsx,ppt,pptx,txt,md,zip,rar,7z,mp3,mp4,avi,mov', minioEndpoint: '', minioAccessKey: '', minioSecretKey: '', minioBucket: '', aliyunEndpoint: '', aliyunAccessKey: '', aliyunSecretKey: '', aliyunBucket: '', tencentSecretId: '', tencentSecretKey: '', tencentBucket: '', tencentRegion: '', rustfsEndpoint: '', rustfsAccessKey: '', rustfsSecretKey: '', rustfsBucket: '' }) },
  { groupCode: 'push', groupName: '推送配置', configValue: JSON.stringify({ dingtalk: { signName: '', tokenId: '' }, feishu: { signName: '', tokenId: '' }, wechat_work: { signName: '', tokenId: '' } }) },
  { groupCode: 'thirdParty', groupName: '第三方登录', configValue: JSON.stringify({ wechat: { enabled: false, appId: '', appSecret: '' }, alipay: { enabled: false, appId: '', privateKey: '', publicKey: '' }, github: { enabled: false, clientId: '', clientSecret: '' } }) },
  { groupCode: 'payment', groupName: '支付配置', configValue: JSON.stringify({ wechatPay: { enabled: false, mchId: '', appId: '', apiV3Key: '', privateKey: '', certSerialNo: '', notifyUrl: '' }, alipay: { enabled: false, appId: '', privateKey: '', publicKey: '', signType: 'RSA2', gatewayUrl: 'https://openapi.alipay.com/gateway.do', notifyUrl: '' } }) },
  { groupCode: 'security', groupName: '安全配置', configValue: JSON.stringify({ encryptEnabled: false, encryptScope: 'partial', encryptPublicKey: '', encryptPrivateKey: '', disableDevtool: false, tokenName: 'Authorization', tokenTimeout: 86400, tokenActiveTimeout: 86400, tokenIsConcurrent: true, tokenIsShare: true, tokenStyle: 'uuid', tokenIsLog: false, tokenIsReadHeader: true, tokenIsPrint: true, sessionTimeout: 86400, concurrentLogin: true }) }
]

export const seedFileConfigs: FileConfig[] = [
  { id: 'fc-1', name: '本地默认', storageType: 'local', master: true, endpoint: '', bucket: 'uploads', accessKey: '', secretKey: '', region: '', domain: '', remark: '开发环境默认' },
  { id: 'fc-2', name: 'MinIO 测试', storageType: 'minio', master: false, endpoint: 'http://localhost:9000', bucket: 'somirk', accessKey: 'minioadmin', secretKey: '******', region: '', domain: '', remark: '' }
]

export const seedFiles: MockFileItem[] = [
  { id: 'f-1', name: 'logo.png', url: 'https://picsum.photos/seed/somirk/320', size: 20480, storageType: 'local', createdAt: '2026-07-20 08:00:00', groupId: 'image', mimeType: 'image/png' },
  { id: 'f-2', name: 'banner.jpg', url: 'https://picsum.photos/seed/banner/320', size: 35840, storageType: 'local', createdAt: '2026-07-20 08:10:00', groupId: 'image', mimeType: 'image/jpeg' },
  { id: 'f-3', name: 'readme.md', url: '#', size: 4096, storageType: 'local', createdAt: '2026-07-20 08:20:00', groupId: 'doc', mimeType: 'text/markdown' },
  { id: 'f-4', name: 'draft.txt', url: '#', size: 1024, storageType: 'local', createdAt: '2026-07-20 08:30:00', mimeType: 'text/plain' },
  { id: 'f-5', name: 'default_avatar.jpg', url: 'https://picsum.photos/seed/avatar/320', size: 18432, storageType: 'local', createdAt: '2026-07-20 08:40:00', groupId: 'fg-test', mimeType: 'image/jpeg' },
  { id: 'f-6', name: 'cover.png', url: 'https://picsum.photos/seed/cover/320', size: 28672, storageType: 'local', createdAt: '2026-07-20 08:45:00', groupId: 'fg-test', mimeType: 'image/png' },
  { id: 'f-7', name: 'intro.mp4', url: '#', size: 1048576, storageType: 'local', createdAt: '2026-07-20 08:50:00', groupId: 'fg-test', mimeType: 'video/mp4' },
  { id: 'f-8', name: 'notes.txt', url: '#', size: 2048, storageType: 'local', createdAt: '2026-07-20 09:00:00', mimeType: 'text/plain' },
  { id: 'f-9', name: 'photo-01.jpg', url: 'https://picsum.photos/seed/photo1/320', size: 24576, storageType: 'local', createdAt: '2026-07-20 09:05:00', mimeType: 'image/jpeg' },
  { id: 'f-10', name: 'photo-02.jpg', url: 'https://picsum.photos/seed/photo2/320', size: 22528, storageType: 'local', createdAt: '2026-07-20 09:10:00', mimeType: 'image/jpeg' }
]

export const seedNotices: NoticeItem[] = [
  {
    id: 'n-1',
    title: '欢迎使用 Somirk Studio',
    content: '这是面向个人开发者的后台脚手架，聚焦常用模块与 Mock 演示。',
    noticeType: 1,
    channels: ['station'],
    targetType: 3,
    targetIds: [],
    status: 1,
    createName: 'admin',
    createTime: '2026-07-20 08:00:00'
  },
  {
    id: 'n-2',
    title: 'v0.2 模块升级说明',
    content: '系统日志、监控、文件、通知、代码生成已按 Mars 交互重做，并保留 Somirk 品牌视觉。',
    noticeType: 2,
    channels: ['station', 'email'],
    targetType: 3,
    targetIds: [],
    status: 1,
    createName: 'admin',
    createTime: '2026-07-20 10:00:00'
  },
  {
    id: 'n-3',
    title: '待发布通知草稿',
    content: '这是一条草稿通知，发布后才会推送给用户。',
    noticeType: 1,
    channels: ['station'],
    targetType: 3,
    targetIds: [],
    status: 0,
    createName: 'admin',
    createTime: '2026-07-20 11:00:00'
  }
]

export const seedNoticeSendLogs: NoticeSendLogItem[] = [
  { id: 'sl-1', noticeId: 'n-1', channel: 'station', status: 1, targetCount: 3, successCount: 3, errorMsg: '', sendTime: '2026-07-20 08:01:00' },
  { id: 'sl-2', noticeId: 'n-2', channel: 'station', status: 1, targetCount: 3, successCount: 3, errorMsg: '', sendTime: '2026-07-20 10:01:00' },
  { id: 'sl-3', noticeId: 'n-2', channel: 'email', status: 2, targetCount: 3, successCount: 1, errorMsg: 'SMTP 未配置', sendTime: '2026-07-20 10:01:05' }
]

export const seedChatUsers: ChatUserItem[] = [
  { id: 'u-2', username: 'demo', nickname: '演示用户', avatar: '', lastMessage: '好的，收到', lastMessageTime: '2026-07-20 11:30:00', isBlocked: false },
  { id: 'u-3', username: 'keevi', nickname: 'Keevi', avatar: '', lastMessage: '明天见', lastMessageTime: '2026-07-19 18:20:00', isBlocked: false }
]

export const seedChatMessages: ChatMessageItem[] = [
  { id: 'cm-1', senderId: 'u-2', senderName: '演示用户', receiverId: 'u-1', content: '你好，管理员', msgType: 1, sendTime: '2026-07-20 11:20:00' },
  { id: 'cm-2', senderId: 'u-1', senderName: 'admin', receiverId: 'u-2', content: '你好，有什么可以帮你？', msgType: 1, sendTime: '2026-07-20 11:22:00' },
  { id: 'cm-3', senderId: 'u-2', senderName: '演示用户', receiverId: 'u-1', content: '好的，收到', msgType: 1, sendTime: '2026-07-20 11:30:00' },
  { id: 'cm-4', senderId: 'u-3', senderName: 'Keevi', receiverId: 'u-1', content: '项目进度更新了', msgType: 1, sendTime: '2026-07-19 18:10:00' },
  { id: 'cm-5', senderId: 'u-1', senderName: 'admin', receiverId: 'u-3', content: '收到，辛苦了', msgType: 1, sendTime: '2026-07-19 18:15:00' },
  { id: 'cm-6', senderId: 'u-3', senderName: 'Keevi', receiverId: 'u-1', content: '明天见', msgType: 1, sendTime: '2026-07-19 18:20:00' }
]

export const seedChatGroups: ChatGroupItem[] = [
  {
    id: 'g-1',
    name: '开发小组',
    ownerId: 'u-1',
    ownerName: 'admin',
    memberCount: 3,
    memberIds: ['u-1', 'u-2', 'u-3'],
    lastMessage: '版本已发布',
    lastMessageTime: '2026-07-20 09:00:00'
  }
]

export const seedChatGroupMessages: ChatGroupMessageItem[] = [
  { id: 'gm-1', groupId: 'g-1', senderId: 'u-1', senderName: 'admin', content: '大家下午好', msgType: 1, sendTime: '2026-07-20 08:50:00' },
  { id: 'gm-2', groupId: 'g-1', senderId: 'u-2', senderName: '演示用户', content: '下午好', msgType: 1, sendTime: '2026-07-20 08:52:00' },
  { id: 'gm-3', groupId: 'g-1', senderId: 'u-3', senderName: 'Keevi', content: '版本已发布', msgType: 1, sendTime: '2026-07-20 09:00:00' }
]
