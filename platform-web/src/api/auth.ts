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
  type?: string
  phoneHint?: string | null
  sliderBase64?: string | null
  sliderY?: number | null
}

export interface OAuthProvider {
  provider: string
  enabled: boolean
  label: string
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
  captcha: (params?: { type?: string; phone?: string }) => {
    const search = new URLSearchParams()
    if (params?.type) search.set('type', params.type)
    if (params?.phone) search.set('phone', params.phone)
    const qs = search.toString()
    return api<CaptchaView>(`/api/v1/auth/captcha${qs ? `?${qs}` : ''}`)
  },
  sendSmsCaptcha: (phone: string) =>
    api<CaptchaView>('/api/v1/auth/captcha/sms', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ phone })
    }),
  checkSliderCaptcha: (body: { captchaId: string; x: number }) =>
    api<string>('/api/v1/auth/captcha/slider/check', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ captchaId: body.captchaId, x: String(Math.round(body.x)) })
    }),
  oauthProviders: () => api<OAuthProvider[]>('/api/v1/auth/oauth/providers'),
  oauthAuthorize: (provider: string, redirectUri: string) =>
    api<{ authorizeUrl: string; state: string }>(
      `/api/v1/auth/oauth/authorize/${provider}?redirectUri=${encodeURIComponent(redirectUri)}`
    )
}
