<script setup lang="ts">
defineProps<{ title?: string; path?: string }>()
</script>

<template>
  <div class="placeholder surface-card">
    <h2>{{ title ?? '页面开发中' }}</h2>
    <p v-if="path">路径：{{ path }}</p>
    <p>该导航项尚未绑定视图组件，可在后续插件或业务模块中注册。</p>
  </div>
</template>

<style scoped>
.placeholder { padding: 2rem; display: grid; gap: .75rem; }
.placeholder h2 { margin: 0; font-size: 1.25rem; }
.placeholder p { margin: 0; color: var(--text-secondary); }
</style>
