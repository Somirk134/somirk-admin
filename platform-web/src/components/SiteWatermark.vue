<script setup lang="ts">
import { computed, watchEffect } from 'vue'
import { useSessionStore } from '@/stores/session'
import { useSiteStore } from '@/stores/site'

const session = useSessionStore()
const site = useSiteStore()

const text = computed(() => {
  if (!site.watermarkEnabled) return ''
  if (site.watermarkType === 'custom') {
    return site.watermarkCustomText || site.siteName
  }
  if (site.watermarkType === 'sitename') {
    return site.siteName
  }
  const username = session.session?.user.displayName || session.session?.user.username || '用户'
  if (site.watermarkType === 'username_time') {
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const stamp = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}`
    return `${username} ${stamp}`
  }
  return username
})

const marks = computed(() => {
  if (!site.watermarkEnabled || !text.value) return []
  return Array.from({ length: 24 }, (_, i) => i)
})

watchEffect(() => {
  // keep reactive dependency for opacity/text updates
  void site.watermarkOpacity
  void text.value
})
</script>

<template>
  <div
    v-if="site.watermarkEnabled && text"
    class="site-watermark"
    aria-hidden="true"
  >
    <span
      v-for="item in marks"
      :key="item"
      class="site-watermark__item"
      :style="{ opacity: site.watermarkOpacity }"
    >
      {{ text }}
    </span>
  </div>
</template>

<style scoped>
.site-watermark {
  pointer-events: none;
  position: fixed;
  inset: 0;
  z-index: 4000;
  overflow: hidden;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 80px 40px;
  padding: 40px;
  transform: rotate(-22deg) scale(1.2);
  user-select: none;
}

.site-watermark__item {
  color: #111827;
  font-size: 16px;
  white-space: nowrap;
  text-align: center;
}
</style>
