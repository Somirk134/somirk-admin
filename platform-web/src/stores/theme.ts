import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { THEME_COLORS } from '@/theme/naive'

export type ThemeMode = 'light' | 'dark' | 'system'

const DEFAULT_PRIMARY = THEME_COLORS[0].color

export const useThemeStore = defineStore('theme', () => {
  const mode = ref<ThemeMode>((localStorage.getItem('somirk-theme') as ThemeMode) || 'light')
  const primaryColor = ref(localStorage.getItem('somirk-primary') || DEFAULT_PRIMARY)
  const headerUsePrimaryColor = ref(localStorage.getItem('somirk-header-primary') === 'true')
  const showTabs = ref(localStorage.getItem('somirk-show-tabs') !== 'false')
  const systemDark = ref(matchMedia('(prefers-color-scheme: dark)').matches)

  const resolved = computed(() =>
    mode.value === 'system' ? (systemDark.value ? 'dark' : 'light') : mode.value
  )
  const isDark = computed(() => resolved.value === 'dark')

  function updateBodyClass() {
    document.documentElement.style.setProperty('--primary-color', primaryColor.value)
    document.body.classList.toggle('dark-theme', isDark.value)
  }

  function apply() {
    localStorage.setItem('somirk-theme', mode.value)
    localStorage.setItem('somirk-primary', primaryColor.value)
    localStorage.setItem('somirk-header-primary', String(headerUsePrimaryColor.value))
    localStorage.setItem('somirk-show-tabs', String(showTabs.value))
    updateBodyClass()
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', event => {
      systemDark.value = event.matches
      updateBodyClass()
    })
  }

  function setMode(value: ThemeMode) {
    mode.value = value
    apply()
  }

  function cycle() {
    setMode(mode.value === 'light' ? 'dark' : 'light')
  }

  function setPrimaryColor(color: string) {
    primaryColor.value = color
    apply()
  }

  function setHeaderUsePrimaryColor(value: boolean) {
    headerUsePrimaryColor.value = value
    apply()
  }

  function setShowTabs(value: boolean) {
    showTabs.value = value
    apply()
  }

  return {
    mode,
    primaryColor,
    headerUsePrimaryColor,
    showTabs,
    resolved,
    isDark,
    apply,
    setMode,
    cycle,
    setPrimaryColor,
    setHeaderUsePrimaryColor,
    setShowTabs,
    updateBodyClass
  }
})
