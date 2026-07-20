<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { NInput, NList, NListItem, NModal, NScrollbar, NText } from 'naive-ui'
import { useNavigationStore } from '@/stores/navigation'
import { routeNavigationItems } from '@/router/dynamic'

const props = defineProps<{ show: boolean }>()
const emit = defineEmits<{ 'update:show': [value: boolean] }>()
const router = useRouter()
const navigation = useNavigationStore()
const query = ref('')

const commands = computed(() =>
  routeNavigationItems(navigation.tree).map(item => ({
    title: item.name,
    path: item.path!
  }))
)

const filtered = computed(() =>
  commands.value.filter(item =>
    `${item.title}${item.path}`.toLowerCase().includes(query.value.toLowerCase())
  )
)

function run(path: string) {
  router.push(path)
  emit('update:show', false)
}

watch(
  () => props.show,
  visible => {
    if (!visible) query.value = ''
  }
)
</script>

<template>
  <NModal
    :show="props.show"
    preset="card"
    title="命令面板"
    style="width: 560px"
    :mask-closable="true"
    @update:show="emit('update:show', $event)"
  >
    <NInput
      v-model:value="query"
      placeholder="输入页面名称或路径…"
      clearable
      autofocus
    >
      <template #prefix>
        <i class="i-carbon-search" />
      </template>
    </NInput>

    <NScrollbar style="max-height: 360px; margin-top: 12px">
      <NList hoverable clickable :show-divider="false">
        <NListItem
          v-for="item in filtered"
          :key="item.path"
          @click="run(item.path)"
        >
          <div class="command-row">
            <NText>{{ item.title }}</NText>
            <NText depth="3">{{ item.path }}</NText>
          </div>
        </NListItem>
        <NListItem v-if="filtered.length === 0">
          <NText depth="3">没有匹配的页面</NText>
        </NListItem>
      </NList>
    </NScrollbar>
  </NModal>
</template>

<style scoped>
.command-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  gap: 12px;
}
</style>
