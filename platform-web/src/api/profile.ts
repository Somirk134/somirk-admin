import { api } from '@/api/client'

export interface DashboardStats {
  userCount: number
  roleCount: number
  menuCount: number
  permissionCount: number
}

export interface DashboardSystemInfo {
  siteName: string
  siteDescription: string
  frontendVersion: string
  backendVersion: string
  frontendFramework: string
  backendFramework: string
  javaVersion: string
  springBootVersion: string
  repositoryUrl: string
  contactWechat: string
  contactEmail: string
  copyright: string
  authorName: string
  authorBio: string
  authorAvatarUrl: string
  databaseLabel: string
  cacheLabel: string
}

export interface DashboardChangelogItem {
  version: string
  date: string
  type: 'default' | 'success' | 'info' | 'warning' | 'error'
  changes: string[]
}

export interface DashboardOverview {
  stats: DashboardStats
  system: DashboardSystemInfo
  changelog: DashboardChangelogItem[]
}

export interface UserProfile {
  id: string
  username: string
  displayName: string
  email: string
  phone: string
  avatar: string
}

export const dashboardApi = {
  stats: () => api<DashboardStats>('/api/v1/dashboard/stats'),
  overview: () => api<DashboardOverview>('/api/v1/dashboard/overview')
}

export const profileApi = {
  get: () => api<UserProfile>('/api/v1/profile'),
  update: (body: Partial<Pick<UserProfile, 'displayName' | 'email' | 'phone' | 'avatar'>>) =>
    api<UserProfile>('/api/v1/profile', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    }),
  changePassword: (body: { oldPassword: string; newPassword: string }) =>
    api<void>('/api/v1/profile/password', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    })
}
