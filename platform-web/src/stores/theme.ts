import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export type ThemeMode = 'light' | 'dark' | 'system'

export const useThemeStore = defineStore('theme', () => {
  const mode = ref<ThemeMode>((localStorage.getItem('somirk-theme') as ThemeMode) || 'system')
  const systemDark = ref(matchMedia('(prefers-color-scheme: dark)').matches)
  const resolved = computed(() => mode.value === 'system' ? (systemDark.value ? 'dark' : 'light') : mode.value)

  function apply() {
    document.documentElement.dataset.theme = resolved.value
    localStorage.setItem('somirk-theme', mode.value)
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', event => {
      systemDark.value = event.matches
      document.documentElement.dataset.theme = resolved.value
    })
  }

  function cycle() {
    mode.value = mode.value === 'system' ? 'light' : mode.value === 'light' ? 'dark' : 'system'
    apply()
  }
  return { mode, resolved, apply, cycle }
})

