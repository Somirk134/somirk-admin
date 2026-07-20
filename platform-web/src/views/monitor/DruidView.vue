<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { NButton, NCard, NIcon, NSpace } from 'naive-ui'
import { OpenOutline, RefreshOutline } from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'

const loading = ref(true)
const frameKey = ref(0)
const frameSrc = '/druid/index.html'

function onLoad() {
  loading.value = false
}

function reload() {
  loading.value = true
  frameKey.value += 1
}

function openExternal() {
  window.open(frameSrc, '_blank', 'noopener,noreferrer')
}

onMounted(() => {
  window.setTimeout(() => { loading.value = false }, 4000)
})
</script>

<template>
  <PageShell title="SQL监控" subtitle="基于 Druid 的 SQL 执行统计、连接池与慢 SQL 监控。">
    <template #extra>
      <NSpace>
        <NButton size="small" secondary @click="reload">
          <template #icon><NIcon :component="RefreshOutline" /></template>
          刷新
        </NButton>
        <NButton size="small" quaternary @click="openExternal">
          <template #icon><NIcon :component="OpenOutline" /></template>
          新窗口
        </NButton>
      </NSpace>
    </template>

    <NCard size="small" bordered class="druid-card" content-style="padding: 0;">
      <iframe
        :key="frameKey"
        class="druid-frame"
        :src="frameSrc"
        title="Druid SQL 监控"
        referrerpolicy="same-origin"
        @load="onLoad"
      />
      <div v-if="loading" class="druid-loading">正在加载 Druid 控制台…</div>
    </NCard>
  </PageShell>
</template>

<style scoped>
.druid-card {
  position: relative;
  overflow: hidden;
  border-radius: 12px;
}
.druid-card :deep(.n-card__content) {
  height: calc(100vh - 200px);
  min-height: 560px;
}
.druid-frame {
  width: 100%;
  height: 100%;
  border: 0;
  display: block;
  background: #fff;
}
.druid-loading {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.78);
  color: #6b7280;
  font-size: 14px;
  pointer-events: none;
}
body.dark-theme .druid-loading {
  background: rgba(24, 24, 28, 0.82);
  color: rgba(255, 255, 255, 0.55);
}
</style>
