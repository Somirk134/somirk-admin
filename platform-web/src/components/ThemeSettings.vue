<script setup lang="ts">
import { NIcon, NPopover, NSwitch } from 'naive-ui'
import { CheckmarkOutline, ColorPaletteOutline } from '@vicons/ionicons5'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import { THEME_COLORS } from '@/theme/naive'

const theme = useThemeStore()

const themeModes: Array<{ label: string; value: ThemeMode; color: string }> = [
  { label: '浅色', value: 'light', color: '#ffffff' },
  { label: '深色', value: 'dark', color: '#18181c' },
  { label: '跟随系统', value: 'system', color: '#e5e7eb' }
]
</script>

<template>
  <NPopover trigger="click" placement="bottom-end" :width="280">
    <template #trigger>
      <div class="header-icon" title="主题设置">
        <NIcon size="20"><ColorPaletteOutline /></NIcon>
      </div>
    </template>
    <div class="theme-panel">
      <div class="theme-section">
        <div class="theme-title">主题风格</div>
        <div class="theme-modes">
          <div
            v-for="item in themeModes"
            :key="item.value"
            class="theme-mode"
            :class="{ active: theme.mode === item.value }"
            @click="theme.setMode(item.value)"
          >
            <div class="theme-mode-preview" :style="{ background: item.color }">
              <NIcon v-if="theme.mode === item.value" :color="item.value === 'light' ? '#18a058' : '#fff'">
                <CheckmarkOutline />
              </NIcon>
            </div>
            <span>{{ item.label }}</span>
          </div>
        </div>
      </div>
      <div class="theme-section">
        <div class="theme-title">主题色</div>
        <div class="color-options">
          <div
            v-for="item in THEME_COLORS"
            :key="item.color"
            class="color-option"
            :class="{ active: theme.primaryColor === item.color }"
            :style="{ backgroundColor: item.color }"
            :title="item.name"
            @click="theme.setPrimaryColor(item.color)"
          >
            <NIcon v-if="theme.primaryColor === item.color" color="#fff"><CheckmarkOutline /></NIcon>
          </div>
        </div>
      </div>
      <div class="theme-section theme-switch-row">
        <span class="theme-title">顶栏应用主题色</span>
        <NSwitch
          :value="theme.headerUsePrimaryColor"
          size="small"
          @update:value="theme.setHeaderUsePrimaryColor"
        />
      </div>
      <div class="theme-section theme-switch-row">
        <span class="theme-title">显示页签栏</span>
        <NSwitch :value="theme.showTabs" size="small" @update:value="theme.setShowTabs" />
      </div>
    </div>
  </NPopover>
</template>

<style scoped>
.header-icon {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  cursor: pointer;
  color: #4b5563;
  transition: background 0.2s;
}

.header-icon:hover {
  background: #f3f4f6;
}

body.dark-theme .header-icon {
  color: #ffffffa6;
}

body.dark-theme .header-icon:hover {
  background: #27272a;
}

.theme-panel {
  padding: 4px;
}

.theme-section {
  margin-bottom: 18px;
}

.theme-section:last-child {
  margin-bottom: 0;
}

.theme-title {
  font-size: 13px;
  font-weight: 600;
  color: #374151;
  margin-bottom: 10px;
}

body.dark-theme .theme-title {
  color: #ffffffd1;
}

.theme-modes {
  display: flex;
  gap: 12px;
}

.theme-mode {
  flex: 1;
  text-align: center;
  cursor: pointer;
}

.theme-mode span {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #6b7280;
}

.theme-mode.active span {
  color: var(--primary-color, #18a058);
}

.theme-mode-preview {
  height: 44px;
  border: 2px solid #e5e7eb;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.theme-mode.active .theme-mode-preview {
  border-color: var(--primary-color, #18a058);
}

.color-options {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.color-option {
  width: 24px;
  height: 24px;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.theme-switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.theme-switch-row .theme-title {
  margin-bottom: 0;
}
</style>
