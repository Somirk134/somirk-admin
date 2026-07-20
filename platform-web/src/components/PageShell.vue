<script setup lang="ts">
import { NCard, NSpace } from 'naive-ui'

defineProps<{
  title?: string
  subtitle?: string
}>()
</script>

<template>
  <div class="page-container">
    <div v-if="title" class="page-header">
      <div>
        <h2 class="page-title">{{ title }}</h2>
        <p v-if="subtitle" class="page-subtitle">{{ subtitle }}</p>
      </div>
      <div v-if="$slots.extra" class="page-extra">
        <slot name="extra" />
      </div>
    </div>
    <slot />
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-title {
  margin: 0 0 4px;
  font-size: 20px;
  font-weight: 700;
  color: #111827;
}

body.dark-theme .page-title {
  color: #ffffffd1;
}

.page-subtitle {
  margin: 0;
  font-size: 14px;
  color: #6b7280;
}

body.dark-theme .page-subtitle {
  color: #ffffff73;
}
</style>
