import { api } from '@/api/client'

export interface RegisterConfigView {
  enabled: boolean
  needAudit: boolean
  defaultRole: string
}

export interface LoginConfigView {
  captchaEnabled: boolean
  captchaType: string
  maxRetryCount: number
  lockTime: number
  rememberMe: boolean
}

export interface CaptchaView {
  captchaId: string
  imageBase64: string
}

export const authApi = {
  register: (body: { username: string; password: string }) =>
    api<'needAudit' | 'ok'>('/api/v1/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    }),
  registerConfig: () => api<RegisterConfigView>('/api/v1/auth/register/config'),
  loginConfig: () => api<LoginConfigView>('/api/v1/auth/login/config'),
  captcha: () => api<CaptchaView>('/api/v1/auth/captcha')
}
