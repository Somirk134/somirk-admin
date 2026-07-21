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
