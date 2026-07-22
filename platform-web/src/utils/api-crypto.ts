import { buildAuthHeaders } from '@/utils/auth-token'

const SESSION_KEY_HEADER = 'X-Crypto-Key'

export interface CryptoConfig {
  enabled: boolean
  global: boolean
  publicKey: string
}

let config: CryptoConfig | null = null
let sessionAesKey: CryptoKey | null = null
let sharedAesKey: CryptoKey | null = null
let rsaPublicKey: CryptoKey | null = null
let rsaPrivateKey: CryptoKey | null = null
let privateKeyBase64 = ''
let sharedAesKeyBase64 = ''
let privateKeyLoaded = false
let pendingAesKeyBase64 = ''
let pendingPrivateKeyBase64 = ''

function cleanBase64(value: string) {
  return value
    .replace(/-----BEGIN PUBLIC KEY-----/g, '')
    .replace(/-----END PUBLIC KEY-----/g, '')
    .replace(/-----BEGIN PRIVATE KEY-----/g, '')
    .replace(/-----END PRIVATE KEY-----/g, '')
    .replace(/\s/g, '')
}

function toBase64(bytes: Uint8Array) {
  let binary = ''
  bytes.forEach(byte => {
    binary += String.fromCharCode(byte)
  })
  return btoa(binary)
}

function fromBase64(value: string) {
  const binary = atob(value)
  const bytes = new Uint8Array(binary.length)
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i)
  return bytes
}

async function importAesKey(base64: string) {
  return crypto.subtle.importKey(
    'raw',
    fromBase64(cleanBase64(base64)),
    { name: 'AES-GCM', length: 128 },
    false,
    ['encrypt', 'decrypt']
  )
}

async function importRsaPublicKey(base64: string) {
  return crypto.subtle.importKey(
    'spki',
    fromBase64(cleanBase64(base64)),
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['encrypt']
  )
}

async function importRsaPrivateKey(base64: string) {
  return crypto.subtle.importKey(
    'pkcs8',
    fromBase64(cleanBase64(base64)),
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['decrypt']
  )
}

async function ensureSessionKey(publicKeyBase64: string) {
  if (!sessionAesKey) {
    sessionAesKey = await crypto.subtle.generateKey({ name: 'AES-GCM', length: 128 }, true, ['encrypt', 'decrypt'])
  }
  if (!rsaPublicKey) {
    rsaPublicKey = await importRsaPublicKey(publicKeyBase64)
  }
  const raw = await crypto.subtle.exportKey('raw', sessionAesKey)
  const wrapped = await crypto.subtle.encrypt({ name: 'RSA-OAEP' }, rsaPublicKey, raw)
  return toBase64(new Uint8Array(wrapped))
}

async function ensurePrivateKey() {
  if (rsaPrivateKey || !privateKeyBase64) return
  rsaPrivateKey = await importRsaPrivateKey(privateKeyBase64)
}

async function ensureSharedAesKey() {
  if (sharedAesKey || !sharedAesKeyBase64) return
  sharedAesKey = await importAesKey(sharedAesKeyBase64)
}

export async function loadPrivateKeyMaterial(force = false) {
  if (privateKeyLoaded && !force) return
  privateKeyLoaded = true
  try {
    const response = await fetch('/api/v1/session/crypto-material', { headers: buildAuthHeaders() })
    if (!response.ok) return
    const body = await response.json() as { data?: { privateKey?: string; aesKey?: string } }
    privateKeyBase64 = body.data?.privateKey ?? ''
    sharedAesKeyBase64 = body.data?.aesKey ?? ''
    rsaPrivateKey = null
    sharedAesKey = null
    if (privateKeyBase64) {
      await ensurePrivateKey()
    }
    if (sharedAesKeyBase64) {
      await ensureSharedAesKey()
    }
  } catch {
    // 未登录或接口不可用
  }
}

async function decryptAesPayload(data: string, aesKey: CryptoKey) {
  const all = fromBase64(data)
  const iv = all.slice(0, 12)
  const cipher = all.slice(12)
  const plain = await crypto.subtle.decrypt({ name: 'AES-GCM', iv }, aesKey, cipher)
  return new TextDecoder().decode(plain)
}

async function decryptWithRsaKey(encryptedKey: string, encryptedData: string) {
  await ensurePrivateKey()
  if (!rsaPrivateKey) throw new Error('私钥未就绪')
  const aesKeyRaw = await crypto.subtle.decrypt(
    { name: 'RSA-OAEP' },
    rsaPrivateKey,
    fromBase64(encryptedKey)
  )
  const aesKey = await crypto.subtle.importKey(
    'raw',
    aesKeyRaw,
    { name: 'AES-GCM', length: 128 },
    false,
    ['decrypt']
  )
  return decryptAesPayload(encryptedData, aesKey)
}

function activeAesKey() {
  return sharedAesKey ?? sessionAesKey
}

export async function loadCryptoConfig(force = false): Promise<CryptoConfig> {
  if (config && !force) return config
  const response = await fetch('/api/v1/site/crypto-public-key', { credentials: 'include' })
  if (!response.ok) {
    config = { enabled: false, global: false, publicKey: '' }
    return config
  }
  const body = await response.json() as { data?: { enabled?: boolean; scope?: string; publicKey?: string } }
  config = {
    enabled: !!body.data?.enabled,
    global: body.data?.scope === 'global',
    publicKey: body.data?.publicKey ?? ''
  }
  if (config.enabled && config.global && config.publicKey && !sharedAesKeyBase64) {
    await ensureSessionKey(config.publicKey)
  } else {
    sessionAesKey = null
    rsaPublicKey = null
  }
  return config
}

export function resetCryptoSession() {
  config = null
  sessionAesKey = null
  sharedAesKey = null
  rsaPublicKey = null
  rsaPrivateKey = null
  privateKeyBase64 = ''
  sharedAesKeyBase64 = ''
  privateKeyLoaded = false
  pendingAesKeyBase64 = ''
  pendingPrivateKeyBase64 = ''
}

/** 保存安全配置前调用：下一轮响应解密优先尝试即将生效的新密钥 */
export function primePendingSecurityKeys(security: {
  encryptPrivateKey?: string
  encryptAesKey?: string
}) {
  pendingAesKeyBase64 = security.encryptAesKey ?? ''
  pendingPrivateKeyBase64 = security.encryptPrivateKey ?? ''
}

export function clearPendingSecurityKeys() {
  pendingAesKeyBase64 = ''
  pendingPrivateKeyBase64 = ''
}

export function shouldUseCrypto() {
  return !!config?.enabled && config.global && !!config.publicKey
}

export async function buildCryptoHeaders(): Promise<Record<string, string>> {
  const current = config ?? await loadCryptoConfig()
  if (!current.enabled || !current.global || !current.publicKey) return {}
  if (sharedAesKeyBase64) {
    return { 'X-Encrypt': '1' }
  }
  const wrapped = await ensureSessionKey(current.publicKey)
  return { [SESSION_KEY_HEADER]: wrapped, 'X-Encrypt': '1' }
}

export async function encryptRequestBody(body: string): Promise<string> {
  const aesKey = activeAesKey()
  if (!shouldUseCrypto() || !aesKey) return body
  const iv = crypto.getRandomValues(new Uint8Array(12))
  const plain = new TextEncoder().encode(body)
  const cipher = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, aesKey, plain)
  const merged = new Uint8Array(iv.length + cipher.byteLength)
  merged.set(iv, 0)
  merged.set(new Uint8Array(cipher), iv.length)
  return JSON.stringify({ encrypted: true, data: toBase64(merged) })
}

async function decryptWithPendingKeys(record: { data: string; key?: string }) {
  if (record.key && pendingPrivateKeyBase64) {
    const key = await importRsaPrivateKey(pendingPrivateKeyBase64)
    const aesKeyRaw = await crypto.subtle.decrypt({ name: 'RSA-OAEP' }, key, fromBase64(record.key))
    const aesKey = await crypto.subtle.importKey(
      'raw',
      aesKeyRaw,
      { name: 'AES-GCM', length: 128 },
      false,
      ['decrypt']
    )
    return decryptAesPayload(record.data, aesKey)
  }
  if (!record.key && pendingAesKeyBase64) {
    const aesKey = await importAesKey(pendingAesKeyBase64)
    return decryptAesPayload(record.data, aesKey)
  }
  return null
}

export async function decryptResponsePayload<T>(payload: unknown): Promise<T> {
  if (!payload || typeof payload !== 'object') return payload as T
  const record = payload as { encrypted?: boolean; data?: string; key?: string }
  if (!record.encrypted || !record.data) return payload as T

  const errors: unknown[] = []
  const aesKey = activeAesKey()
  if (!record.key && aesKey) {
    try {
      const plainText = await decryptAesPayload(record.data, aesKey)
      return JSON.parse(plainText) as T
    } catch (error) {
      errors.push(error)
    }
  }
  if (record.key) {
    try {
      const plainText = await decryptWithRsaKey(record.key, record.data)
      return JSON.parse(plainText) as T
    } catch (error) {
      errors.push(error)
    }
  }
  if (sessionAesKey && !record.key) {
    try {
      const plainText = await decryptAesPayload(record.data, sessionAesKey)
      return JSON.parse(plainText) as T
    } catch (error) {
      errors.push(error)
    }
  }
  if (pendingAesKeyBase64 || pendingPrivateKeyBase64) {
    try {
      const encrypted = { data: record.data, key: record.key }
      const plainText = await decryptWithPendingKeys(encrypted)
      if (plainText) return JSON.parse(plainText) as T
    } catch (error) {
      errors.push(error)
    }
  }
  if (errors.length > 0) {
    console.warn('[crypto] 响应解密失败', errors[0])
  }
  return payload as T
}

export function generateAesKeyBase64() {
  return toBase64(crypto.getRandomValues(new Uint8Array(16)))
}

/** 保存安全配置后，用表单中的密钥立即同步本地加解密状态，避免轮换密钥后的空窗期 */
export async function applySavedSecurityCrypto(security: {
  encryptEnabled?: boolean
  encryptScope?: string
  encryptPublicKey?: string
  encryptPrivateKey?: string
  encryptAesKey?: string
}) {
  const global = security.encryptScope === 'global'
  const enabled = !!security.encryptEnabled || global
  if (!enabled || !security.encryptPublicKey) {
    resetCryptoSession()
    return
  }
  config = {
    enabled: true,
    global,
    publicKey: security.encryptPublicKey
  }
  sessionAesKey = null
  rsaPublicKey = null
  privateKeyBase64 = security.encryptPrivateKey ?? ''
  sharedAesKeyBase64 = security.encryptAesKey ?? ''
  rsaPrivateKey = null
  sharedAesKey = null
  privateKeyLoaded = true
  if (sharedAesKeyBase64) {
    await ensureSharedAesKey()
  }
  if (privateKeyBase64) {
    await ensurePrivateKey()
  }
}
