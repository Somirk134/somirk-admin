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
  <PageShell>
    <NCard size="small" bordered class="druid-card" content-style="padding: 0;">
      <div class="druid-toolbar">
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
      </div>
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
  display: flex;
  flex-direction: column;
}
.druid-toolbar {
  display: flex;
  justify-content: flex-end;
  padding: 10px 12px;
  border-bottom: 1px solid #e5e7eb;
}
body.dark-theme .druid-toolbar {
  border-bottom-color: #3f3f46;
}
.druid-frame {
  flex: 1;
  min-height: 0;
  width: 100%;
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
