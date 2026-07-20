import { setAuthenticated } from './db'

const MOCK_CREDENTIALS = { username: 'admin', password: 'Somirk@2026' }

export function mockLogin(username: string, password: string) {
  if (username !== MOCK_CREDENTIALS.username || password !== MOCK_CREDENTIALS.password) {
    throw new Error('用户名或密码错误')
  }
  setAuthenticated(true)
}

export function mockLogout() {
  setAuthenticated(false)
}
