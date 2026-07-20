<script setup lang="ts">
import { computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import {
  darkTheme,
  dateZhCN,
  NConfigProvider,
  NDialogProvider,
  NGlobalStyle,
  NLoadingBarProvider,
  NMessageProvider,
  NNotificationProvider,
  zhCN
} from 'naive-ui'
import { useThemeStore } from '@/stores/theme'
import { useSiteStore } from '@/stores/site'
import { darkThemeOverrides, lightThemeOverrides } from '@/theme/naive'
import SiteWatermark from '@/components/SiteWatermark.vue'

const theme = useThemeStore()
const site = useSiteStore()
const route = useRoute()
const isAuthPage = computed(() => route.path === '/login' || route.path === '/register')
const naiveTheme = computed(() => (isAuthPage.value ? null : theme.isDark ? darkTheme : null))
const themeOverrides = computed(() =>
  isAuthPage.value
    ? undefined
    : theme.isDark
      ? darkThemeOverrides(theme.primaryColor)
      : lightThemeOverrides(theme.primaryColor)
)

onMounted(() => {
  theme.apply()
  void site.loadFromConfig()
})
watch(() => [theme.isDark, theme.primaryColor], theme.updateBodyClass)
</script>

<template>
  <NConfigProvider
    :theme="naiveTheme"
    :theme-overrides="themeOverrides"
    :locale="zhCN"
    :date-locale="dateZhCN"
  >
    <NGlobalStyle />
    <NLoadingBarProvider>
      <NDialogProvider>
        <NNotificationProvider>
          <NMessageProvider>
            <RouterView />
            <SiteWatermark />
          </NMessageProvider>
        </NNotificationProvider>
      </NDialogProvider>
    </NLoadingBarProvider>
  </NConfigProvider>
</template>
