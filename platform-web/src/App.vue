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
import { darkThemeOverrides, lightThemeOverrides } from '@/theme/naive'

const theme = useThemeStore()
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

onMounted(theme.apply)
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
          </NMessageProvider>
        </NNotificationProvider>
      </NDialogProvider>
    </NLoadingBarProvider>
  </NConfigProvider>
</template>
