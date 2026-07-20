<script setup lang="ts">
import { computed, type Component } from 'vue'
import { NIcon } from 'naive-ui'
import { PieChartOutline, ServerOutline } from '@vicons/ionicons5'
import { resolveNavIcon } from '@/utils/icons'

const props = defineProps<{
  icon?: string | null
  path?: string | null
  id?: string | null
  name?: string | null
  size?: number
}>()

const isServerManager = computed(() =>
  props.path === '/monitor/server-manager'
  || props.id === 'nav-server-manager'
  || props.name === '服务器管理'
  || props.icon === 'ServerOutline'
)

const isDruid = computed(() =>
  props.path === '/monitor/druid'
  || props.id === 'nav-druid'
  || props.name === 'SQL监控'
  || props.icon === 'PieChartOutline'
)

const fallback = computed<Component>(() => resolveNavIcon(props.icon, props.path))
</script>

<template>
  <NIcon :size="size ?? 18">
    <ServerOutline v-if="isServerManager" />
    <PieChartOutline v-else-if="isDruid" />
    <component :is="fallback" v-else />
  </NIcon>
</template>
