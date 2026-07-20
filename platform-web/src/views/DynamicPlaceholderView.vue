<script setup lang="ts">
import { NButton, NResult } from 'naive-ui'
import { useRoute, useRouter } from 'vue-router'
import PageShell from '@/components/PageShell.vue'

const route = useRoute()
const router = useRouter()
</script>

<template>
  <PageShell title="页面未配置" subtitle="该导航项尚未绑定视图组件。">
    <NResult status="info" title="页面开发中" :description="`路径：${route.fullPath}`">
      <template #footer>
        <NButton type="primary" @click="router.push('/')">返回控制台</NButton>
      </template>
    </NResult>
  </PageShell>
</template>
