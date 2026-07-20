<script setup lang="ts">
import { computed } from 'vue'
import { useThemeStore } from '@/stores/theme'
import { useSiteStore } from '@/stores/site'

const props = defineProps<{
  collapsed?: boolean
  inverted?: boolean
}>()

const theme = useThemeStore()
const site = useSiteStore()

const titleParts = computed(() => {
  const name = (site.siteName || 'Somirk Admin').trim()
  const parts = name.split(/\s+/)
  if (parts.length >= 2) {
    return { primary: parts[0], secondary: parts.slice(1).join(' ') }
  }
  return { primary: name, secondary: site.siteDescription || 'Admin' }
})

const markLetter = computed(() => titleParts.value.primary.slice(0, 1).toUpperCase() || 'S')
</script>

<template>
  <div class="somirk-logo" :class="{ collapsed: props.collapsed, inverted: props.inverted }">
    <div
      v-if="site.siteLogo"
      class="somirk-mark somirk-mark-image"
      :style="props.inverted ? undefined : undefined"
    >
      <img :src="site.siteLogo" alt="logo" />
    </div>
    <div
      v-else
      class="somirk-mark"
      :style="{
        background: props.inverted ? '#fff' : `linear-gradient(135deg, ${theme.primaryColor} 0%, #111827 100%)`,
        color: props.inverted ? theme.primaryColor : '#fff'
      }"
    >
      <span class="somirk-mark-letter">{{ markLetter }}</span>
    </div>
    <div v-if="!props.collapsed" class="somirk-wordmark">
      <strong>{{ titleParts.primary }}</strong>
      <span>{{ titleParts.secondary }}</span>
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
  overflow: hidden;
}

.somirk-mark-image {
  background: #fff;
  padding: 2px;
}

.somirk-mark-image img {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.somirk-mark-letter {
  font-size: 16px;
  font-weight: 800;
  line-height: 1;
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
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.somirk-wordmark span {
  font-size: 11px;
  font-weight: 600;
  color: #6b7280;
  letter-spacing: 0.08em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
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
