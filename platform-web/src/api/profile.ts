import { api } from '@/api/client'

export interface DashboardStats {
  userCount: number
  roleCount: number
  menuCount: number
  permissionCount: number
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
  stats: () => api<DashboardStats>('/api/v1/dashboard/stats')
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
