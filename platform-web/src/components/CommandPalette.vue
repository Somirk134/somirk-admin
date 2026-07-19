<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useNavigationStore } from '@/stores/navigation'
import { routeNavigationItems } from '@/router/dynamic'

const props = defineProps<{ show: boolean }>()
const emit = defineEmits<{ 'update:show': [value: boolean] }>()
const router = useRouter()
const navigation = useNavigationStore()
const query = ref('')

const commands = computed(() => routeNavigationItems(navigation.tree).map(item => ({
  title: item.name,
  hint: item.source,
  path: item.path!
})))

const filtered = computed(() => commands.value.filter(item =>
  `${item.title}${item.hint}${item.path}`.toLowerCase().includes(query.value.toLowerCase())))

function run(path: string) { router.push(path); emit('update:show', false); query.value = '' }
</script>

<template>
  <NModal :show="props.show" :mask-closable="true" @update:show="emit('update:show', $event)">
    <div class="command-panel surface-card" role="dialog" aria-label="命令面板">
      <div class="command-input"><i class="i-carbon-search" /><input v-model="query" autofocus placeholder="输入命令或页面名称…" /></div>
      <div class="command-list">
        <button v-for="item in filtered" :key="item.path" class="command-row focus-ring" @click="run(item.path)">
          <span>{{ item.title }}</span><small>{{ item.hint }}</small>
        </button>
      </div>
    </div>
  </NModal>
</template>
