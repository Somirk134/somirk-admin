import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/client'

export interface SiteBranding {
  siteName: string
  siteDescription: string
  siteLogo: string
  copyright: string
  icp: string
  watermarkEnabled: boolean
  watermarkType: string
  watermarkCustomText: string
  watermarkOpacity: number
  disableDevtool: boolean
}

export const useSiteStore = defineStore('site', () => {
  const siteName = ref('Somirk Admin')
  const siteDescription = ref('个人开发者后台脚手架')
  const siteLogo = ref('')
  const copyright = ref('© Somirk')
  const icp = ref('')
  const watermarkEnabled = ref(false)
  const watermarkType = ref('username')
  const watermarkCustomText = ref('')
  const watermarkOpacity = ref(0.1)
  const disableDevtool = ref(false)
  let loaded = false
  let cleanupDevtool: (() => void) | null = null

  function applyBranding(value: Partial<SiteBranding>) {
    if (value.siteName) siteName.value = String(value.siteName)
    if (value.siteDescription != null) siteDescription.value = String(value.siteDescription)
    if (value.siteLogo != null) siteLogo.value = String(value.siteLogo)
    if (value.copyright != null) copyright.value = String(value.copyright)
    if (value.icp != null) icp.value = String(value.icp)
    if (value.watermarkEnabled != null) watermarkEnabled.value = !!value.watermarkEnabled
    if (value.watermarkType) watermarkType.value = String(value.watermarkType)
    if (value.watermarkCustomText != null) watermarkCustomText.value = String(value.watermarkCustomText)
    if (value.watermarkOpacity != null) watermarkOpacity.value = Number(value.watermarkOpacity)
    if (value.disableDevtool != null) disableDevtool.value = !!value.disableDevtool
    syncDocumentTitle()
    applyDevtoolGuard()
  }

  function applySystemConfig(value: Record<string, unknown>) {
    applyBranding({
      siteName: String(value.siteName || siteName.value),
      siteDescription: String(value.siteDescription ?? siteDescription.value),
      siteLogo: String(value.siteLogo ?? ''),
      copyright: String(value.copyright ?? copyright.value),
      icp: String(value.icp ?? ''),
      watermarkEnabled: !!value.watermarkEnabled,
      watermarkType: String(value.watermarkType || 'username'),
      watermarkCustomText: String(value.watermarkCustomText ?? ''),
      watermarkOpacity: Number(value.watermarkOpacity ?? 0.1)
    })
  }

  function syncDocumentTitle() {
    const current = document.title
    const page = current.includes(' - ') ? current.split(' - ')[0] : ''
    document.title = page && page !== siteName.value ? `${page} - ${siteName.value}` : siteName.value
  }

  function applyDevtoolGuard() {
    cleanupDevtool?.()
    cleanupDevtool = null
    if (!disableDevtool.value) return

    const blockContext = (event: Event) => event.preventDefault()
    const blockKeys = (event: KeyboardEvent) => {
      const key = event.key.toLowerCase()
      if (
        event.key === 'F12' ||
        (event.ctrlKey && event.shiftKey && (key === 'i' || key === 'j' || key === 'c')) ||
        (event.ctrlKey && key === 'u')
      ) {
        event.preventDefault()
        event.stopPropagation()
      }
    }
    document.addEventListener('contextmenu', blockContext)
    document.addEventListener('keydown', blockKeys, true)
    cleanupDevtool = () => {
      document.removeEventListener('contextmenu', blockContext)
      document.removeEventListener('keydown', blockKeys, true)
    }
  }

  async function loadFromConfig(force = false) {
    if (loaded && !force) return
    try {
      const branding = await api<SiteBranding>('/api/v1/site/branding')
      applyBranding(branding)
      loaded = true
    } catch {
      // ignore bootstrap failures
    }
  }

  return {
    siteName,
    siteDescription,
    siteLogo,
    copyright,
    icp,
    watermarkEnabled,
    watermarkType,
    watermarkCustomText,
    watermarkOpacity,
    disableDevtool,
    loadFromConfig,
    applySystemConfig,
    applyBranding,
    syncDocumentTitle
  }
})
