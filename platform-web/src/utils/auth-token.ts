const TOKEN_STORAGE_KEY = 'somirk-auth-token'
const TOKEN_NAME_KEY = 'somirk-auth-token-name'

export function getAuthTokenName() {
  return localStorage.getItem(TOKEN_NAME_KEY) || 'Authorization'
}

export function setAuthTokenName(name: string) {
  localStorage.setItem(TOKEN_NAME_KEY, name)
}

export function getAuthToken() {
  return localStorage.getItem(TOKEN_STORAGE_KEY)
}

export function setAuthToken(token: string, tokenName = getAuthTokenName()) {
  if (!token) return
  localStorage.setItem(TOKEN_STORAGE_KEY, token)
  localStorage.setItem(TOKEN_NAME_KEY, tokenName)
}

export function clearAuthToken() {
  localStorage.removeItem(TOKEN_STORAGE_KEY)
}

export function buildAuthHeaders(headers = new Headers()) {
  const token = getAuthToken()
  if (token) {
    headers.set(getAuthTokenName(), token)
  }
  return headers
}

export function captureAuthTokenFromUrl() {
  const params = new URLSearchParams(window.location.search)
  const tokenName = getAuthTokenName()
  const token = params.get(tokenName) || params.get('token')
  if (!token) return false
  setAuthToken(token, tokenName)
  params.delete(tokenName)
  params.delete('token')
  params.delete('oauth')
  params.delete('provider')
  const query = params.toString()
  const nextUrl = `${window.location.pathname}${query ? `?${query}` : ''}${window.location.hash}`
  window.history.replaceState({}, '', nextUrl)
  return true
}
