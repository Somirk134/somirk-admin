<script setup lang="ts">
import { computed } from 'vue'
import { NButton, NIcon, NInput, NPopover } from 'naive-ui'
import { navIconMap } from '@/utils/icons'

const model = defineModel<string>({ default: '' })

const iconOptions = computed(() =>
  Object.keys(navIconMap).map(name => ({
    name,
    component: navIconMap[name]
  }))
)

function selectIcon(name: string) {
  model.value = name
}
</script>

<template>
  <NPopover trigger="click" placement="bottom-start" :width="320">
    <template #trigger>
      <NInput :value="model" readonly placeholder="选择图标" @click.stop>
        <template #prefix>
          <NIcon v-if="model && navIconMap[model]" size="18">
            <component :is="navIconMap[model]" />
          </NIcon>
        </template>
        <template #suffix>
          <NButton text size="small">选择</NButton>
        </template>
      </NInput>
    </template>
    <div class="icon-grid">
      <button
        v-for="item in iconOptions"
        :key="item.name"
        type="button"
        class="icon-item"
        :class="{ active: model === item.name }"
        :title="item.name"
        @click="selectIcon(item.name)"
      >
        <NIcon size="20"><component :is="item.component" /></NIcon>
      </button>
    </div>
  </NPopover>
</template>

<style scoped>
.icon-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 8px;
  padding: 4px;
}

.icon-item {
  height: 40px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #4b5563;
}

.icon-item:hover,
.icon-item.active {
  border-color: var(--primary-color, #18a058);
  color: var(--primary-color, #18a058);
  background: color-mix(in srgb, var(--primary-color, #18a058) 10%, white);
}

body.dark-theme .icon-item {
  background: #18181c;
  border-color: #3f3f46;
  color: #ffffffa6;
}
</style>
