import { api } from '@/api/client'

export const authApi = {
  register: (body: { username: string; password: string }) =>
    api<'needAudit' | 'ok'>('/api/v1/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    })
}
