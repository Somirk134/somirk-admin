<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/api/client'
import { usePermissionStore } from '@/stores/permission'

interface Plugin { id: string; name: string; version: string; status: string; frontend?: string }
const plugins = ref<Plugin[]>([])
const file = ref<File>()
const permission = usePermissionStore()

async function load() { plugins.value = await api<Plugin[]>('/api/v1/plugins') }
async function install() { if (!file.value) return; const body = new FormData(); body.append('file', file.value); await api('/api/v1/plugins/install', { method: 'POST', body }); await load() }
async function action(id: string, name: 'start' | 'stop') { await api(`/api/v1/plugins/${id}/${name}`, { method: 'POST' }); await load() }
onMounted(load)
</script>

<template>
  <div class="content-stack">
    <header class="page-heading"><div><span class="eyebrow">EXTENSIONS</span><h1>插件中心</h1><p>通过受控扩展点安全地增强平台能力。</p></div></header>
    <section v-if="permission.can('platform:plugin:install')" class="upload-card surface-card"><input type="file" accept=".jar,.zip" @change="file = ($event.target as HTMLInputElement).files?.[0]" /><button class="primary-button" :disabled="!file" @click="install">安装插件</button></section>
    <section class="plugin-list surface-card">
      <div v-if="!plugins.length" class="empty-state"><i class="i-carbon-plug" /><h3>尚未安装运行时插件</h3><p>构建示例插件后，在这里上传 JAR 即可在线启动。</p></div>
      <article v-for="plugin in plugins" :key="plugin.id" class="plugin-row"><div class="plugin-logo">P</div><div><strong>{{ plugin.name }}</strong><p>{{ plugin.id }} · {{ plugin.version }}</p></div><span class="status">{{ plugin.status }}</span><button v-if="plugin.status !== 'RUNNING'" @click="action(plugin.id, 'start')">启动</button><button v-else @click="action(plugin.id, 'stop')">停止</button></article>
    </section>
  </div>
</template>
