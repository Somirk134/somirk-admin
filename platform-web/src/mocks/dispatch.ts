import { handleConfigGroup, handleFileConfig } from './handlers/extra'
import { handleCodegen } from './handlers/codegen'
import { handleFileExtras, handleMonitorExtra, handleMonitorLogs } from './handlers/monitor'
import { handleMessage } from './handlers/message'
import { handleDashboard, handleNavigation, handlePermissions, handleProfile, handleSession } from './handlers/core'
import { handleSystem } from './handlers/system'

export function useMock() {
  return import.meta.env.VITE_USE_MOCK === 'true'
}

export async function mockDispatch<T>(url: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const path = url.split('?')[0]
  let body: unknown = undefined
  try { body = init.body ? JSON.parse(String(init.body)) : undefined } catch { body = undefined }

  const handlers = [
    () => handleSession(method, path, body, url),
    () => handleNavigation(method, path),
    () => handlePermissions(method, path),
    () => handleDashboard(method, path),
    () => handleProfile(method, path, body),
    () => handleSystem(method, path, init),
    () => handleConfigGroup(method, path, init),
    () => handleFileConfig(method, path, init),
    () => handleFileExtras(method, url, init),
    () => handleMonitorLogs(method, url),
    () => handleMonitorExtra(method, url, init),
    () => handleMessage(method, url, init),
    () => handleCodegen(method, path, init)
  ]

  for (const run of handlers) {
    const result = run()
    if (result !== undefined) return result as T
  }

  throw new Error(`Mock 未实现: ${method} ${path}`)
}
