import { defineStore } from 'pinia'
import { ref } from 'vue'
import { configGroupApi } from '@/api/integration'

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

  async function loadFromConfig() {
    try {
      const group = await configGroupApi.get('system')
      const value = JSON.parse(group.configValue)
      siteName.value = value.siteName || siteName.value
      siteDescription.value = value.siteDescription || siteDescription.value
      siteLogo.value = value.siteLogo || ''
      copyright.value = value.copyright || copyright.value
      icp.value = value.icp || ''
      watermarkEnabled.value = !!value.watermarkEnabled
      watermarkType.value = value.watermarkType || 'username'
      watermarkCustomText.value = value.watermarkCustomText || ''
      watermarkOpacity.value = value.watermarkOpacity ?? 0.1
    } catch {
      // ignore in mock bootstrap
    }
  }

  function applySystemConfig(value: Record<string, unknown>) {
    siteName.value = String(value.siteName || siteName.value)
    siteDescription.value = String(value.siteDescription || siteDescription.value)
    siteLogo.value = String(value.siteLogo || '')
    copyright.value = String(value.copyright || copyright.value)
    icp.value = String(value.icp || '')
    watermarkEnabled.value = !!value.watermarkEnabled
    watermarkType.value = String(value.watermarkType || 'username')
    watermarkCustomText.value = String(value.watermarkCustomText || '')
    watermarkOpacity.value = Number(value.watermarkOpacity ?? 0.1)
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
    loadFromConfig,
    applySystemConfig
  }
})
