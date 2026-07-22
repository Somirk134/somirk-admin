export class ApiClientError extends Error {
  readonly code?: string
  readonly traceId?: string
  readonly status?: number

  constructor(message: string, options?: { code?: string; traceId?: string; status?: number }) {
    super(message)
    this.name = 'ApiClientError'
    this.code = options?.code
    this.traceId = options?.traceId
    this.status = options?.status
  }
}

export function getApiErrorMessage(error: unknown, fallback = '请求失败') {
  if (error instanceof ApiClientError) {
    return error.message
  }
  if (error instanceof Error && error.message) {
    return error.message
  }
  return fallback
}
