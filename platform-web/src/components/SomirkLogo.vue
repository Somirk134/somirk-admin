<script setup lang="ts">
import { useThemeStore } from '@/stores/theme'

defineProps<{
  collapsed?: boolean
  inverted?: boolean
}>()

const theme = useThemeStore()
</script>

<template>
  <div class="somirk-logo" :class="{ collapsed, inverted }">
    <div
      class="somirk-mark"
      :style="{
        background: inverted ? '#fff' : `linear-gradient(135deg, ${theme.primaryColor} 0%, #111827 100%)`,
        color: inverted ? theme.primaryColor : '#fff'
      }"
    >
      <svg viewBox="0 0 32 32" aria-hidden="true">
        <path
          d="M8 22V10l6 6 6-6v12h-3.2V14.8L14 18.8l-3.8-4V22H8z"
          fill="currentColor"
        />
      </svg>
    </div>
    <div v-if="!collapsed" class="somirk-wordmark">
      <strong>Somirk</strong>
      <span>Studio</span>
    </div>
  </div>
</template>

<style scoped>
.somirk-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.somirk-logo.collapsed {
  justify-content: center;
}

.somirk-mark {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 8px 20px rgba(17, 24, 39, 0.18);
}

.somirk-mark svg {
  width: 20px;
  height: 20px;
}

.somirk-wordmark {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
  min-width: 0;
}

.somirk-wordmark strong {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: 0.02em;
  color: #111827;
}

.somirk-wordmark span {
  font-size: 11px;
  font-weight: 600;
  color: #6b7280;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.somirk-logo.inverted .somirk-wordmark strong {
  color: #fff;
}

.somirk-logo.inverted .somirk-wordmark span {
  color: rgba(255, 255, 255, 0.72);
}

body.dark-theme .somirk-wordmark strong {
  color: #ffffffd1;
}

body.dark-theme .somirk-wordmark span {
  color: #ffffff73;
}
</style>
