<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { darkTheme, NConfigProvider, NDialogProvider, NMessageProvider, NNotificationProvider } from 'naive-ui'
import { useThemeStore } from '@/stores/theme'

const theme = useThemeStore()
const naiveTheme = computed(() => theme.resolved === 'dark' ? darkTheme : null)
onMounted(theme.apply)
</script>

<template>
  <NConfigProvider :theme="naiveTheme">
    <NDialogProvider><NNotificationProvider><NMessageProvider><RouterView /></NMessageProvider></NNotificationProvider></NDialogProvider>
  </NConfigProvider>
</template>

