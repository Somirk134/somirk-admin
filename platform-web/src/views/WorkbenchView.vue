<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/api/client'

interface Workbench { greeting: string; stats: Array<{ label: string; value: string | number; trend: string }>; widgets: Array<{ id: string; title: string }> }
const data = ref<Workbench>()
onMounted(async () => { data.value = await api<Workbench>('/api/v1/workbench') })
</script>

<template>
  <div v-if="data" class="content-stack">
    <header class="page-heading"><div><span class="eyebrow">OVERVIEW</span><h1>{{ data.greeting }}</h1><p>这是你今天的组织动态与平台运行概览。</p></div><button class="secondary-button">自定义工作台</button></header>
    <div class="stats-grid">
      <article v-for="stat in data.stats" :key="stat.label" class="stat-card surface-card"><span>{{ stat.label }}</span><strong>{{ stat.value }}</strong><small>{{ stat.trend }}</small></article>
    </div>
    <div class="widget-grid">
      <article class="widget surface-card"><div class="widget-title"><h3>快捷操作</h3><button>•••</button></div><div class="quick-actions"><button><i class="i-carbon-user-follow" />邀请成员</button><button><i class="i-carbon-add-alt" />创建应用</button><button><i class="i-carbon-plug" />安装插件</button></div></article>
      <article class="widget activity-widget surface-card"><div class="widget-title"><h3>最近动态</h3><button>查看全部</button></div><ul><li><span class="activity-icon">S</span><div><strong>平台初始化完成</strong><p>系统 · 刚刚</p></div></li><li><span class="activity-icon violet">P</span><div><strong>插件运行时已就绪</strong><p>插件中心 · 5 分钟前</p></div></li></ul></article>
    </div>
  </div>
</template>

