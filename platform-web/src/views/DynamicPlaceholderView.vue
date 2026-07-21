<script setup lang="ts">
import { NButton, NResult } from 'naive-ui'
import { useRoute, useRouter } from 'vue-router'
import PageShell from '@/components/PageShell.vue'

const route = useRoute()
const router = useRouter()
</script>

<template>
  <PageShell>
    <NResult status="info" title="页面开发中" :description="`路径：${route.fullPath}`">
      <template #footer>
        <NButton type="primary" @click="router.push('/')">返回控制台</NButton>
      </template>
    </NResult>
  </PageShell>
</template>
