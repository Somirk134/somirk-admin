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
  const username = session.session?.user.displayName || session.session?.user.username || site.siteName || '用户'
  if (site.watermarkType === 'username_time') {
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const stamp = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}`
    return `${username} ${stamp}`
  }
  return username
})

const patternUrl = computed(() => {
  if (!text.value) return ''
  const label = text.value.replace(/[<>&"]/g, (ch) => ({
    '<': '&lt;',
    '>': '&gt;',
    '&': '&amp;',
    '"': '&quot;'
  }[ch] as string))
  const opacity = Math.min(0.35, Math.max(0.12, (site.watermarkOpacity || 0.12) * 1.4))
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="160" height="100" viewBox="0 0 160 100">
  <text x="80" y="56" text-anchor="middle" fill="rgba(148,163,184,${opacity})" font-size="14" font-family="Segoe UI, PingFang SC, Microsoft YaHei, sans-serif" font-weight="600" transform="rotate(-24 80 50)">${label}</text>
</svg>`
  return `url("data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}")`
})

watchEffect(() => {
  void site.watermarkOpacity
  void text.value
})
</script>

<template>
  <Teleport to="body">
    <div
      v-if="site.watermarkEnabled && text"
      class="site-watermark"
      aria-hidden="true"
    >
      <div class="site-watermark__layer" :style="{ backgroundImage: patternUrl }" />
    </div>
  </Teleport>
</template>

<style scoped>
.site-watermark {
  pointer-events: none;
  position: fixed;
  inset: 0;
  z-index: 4000;
  overflow: hidden;
  user-select: none;
}

.site-watermark__layer {
  position: absolute;
  inset: -50%;
  width: 200%;
  height: 200%;
  background-repeat: repeat;
  background-size: 140px 88px;
  /* 深色/浅色区域都能看见 */
  mix-blend-mode: difference;
  opacity: 0.55;
}

body.dark-theme .site-watermark__layer {
  mix-blend-mode: soft-light;
  opacity: 0.75;
  filter: none;
}
</style>
