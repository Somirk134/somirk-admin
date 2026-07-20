<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  NAvatar,
  NButton,
  NCard,
  NForm,
  NFormItem,
  NGi,
  NGrid,
  NInput,
  NRadioButton,
  NRadioGroup,
  NSpace,
  NTabPane,
  NTabs,
  NText,
  useMessage
} from 'naive-ui'
import PageShell from '@/components/PageShell.vue'
import { profileApi, type UserProfile } from '@/api/profile'
import { useSessionStore } from '@/stores/session'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import { THEME_COLORS } from '@/theme/naive'

const message = useMessage()
const session = useSessionStore()
const theme = useThemeStore()
const profile = ref<UserProfile | null>(null)
const saving = ref(false)
const passwordSaving = ref(false)

const form = ref({
  displayName: '',
  email: '',
  phone: '',
  avatar: ''
})

const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const avatarInitial = computed(() => {
  const name = form.value.displayName || profile.value?.username || '管'
  return name.slice(0, 1).toUpperCase()
})

const themeOptions: Array<{ label: string; value: ThemeMode }> = [
  { label: '浅色', value: 'light' },
  { label: '深色', value: 'dark' },
  { label: '跟随系统', value: 'system' }
]

async function load() {
  profile.value = await profileApi.get()
  form.value = {
    displayName: profile.value.displayName,
    email: profile.value.email,
    phone: profile.value.phone,
    avatar: profile.value.avatar
  }
}

async function saveProfile() {
  saving.value = true
  try {
    profile.value = await profileApi.update({ ...form.value })
    await session.load()
    message.success('资料已保存')
  } catch (cause) {
    message.error(cause instanceof Error ? cause.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function savePassword() {
  if (passwordForm.value.newPassword !== passwordForm.value.confirmPassword) {
    message.warning('两次输入的新密码不一致')
    return
  }
  passwordSaving.value = true
  try {
    await profileApi.changePassword({
      oldPassword: passwordForm.value.oldPassword,
      newPassword: passwordForm.value.newPassword
    })
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
    message.success('密码已更新')
  } catch (cause) {
    message.error(cause instanceof Error ? cause.message : '修改失败')
  } finally {
    passwordSaving.value = false
  }
}

function setTheme(mode: ThemeMode) {
  theme.setMode(mode)
}

onMounted(load)
</script>

<template>
  <PageShell title="个人中心" subtitle="管理个人资料、密码与界面偏好。">
    <NGrid cols="1 m:3" responsive="screen" :x-gap="16" :y-gap="16">
      <NGi>
        <NCard :bordered="false">
          <NSpace vertical align="center" :size="12">
            <NAvatar round :size="80" :src="form.avatar || undefined" color="#18a058">
              {{ form.avatar ? undefined : avatarInitial }}
            </NAvatar>
            <NText strong style="font-size: 18px">{{ profile?.displayName ?? '加载中…' }}</NText>
            <NText depth="3">@{{ profile?.username }}</NText>
          </NSpace>
        </NCard>
      </NGi>

      <NGi span="1 m:2">
        <NCard :bordered="false">
          <NTabs type="line" animated>
            <NTabPane name="info" tab="基本资料">
              <NForm label-placement="top" style="max-width: 480px; margin-top: 8px">
                <NFormItem label="显示名称">
                  <NInput v-model:value="form.displayName" placeholder="显示名称" />
                </NFormItem>
                <NFormItem label="邮箱">
                  <NInput v-model:value="form.email" placeholder="邮箱" />
                </NFormItem>
                <NFormItem label="手机号">
                  <NInput v-model:value="form.phone" placeholder="手机号" />
                </NFormItem>
                <NFormItem label="头像地址">
                  <NInput v-model:value="form.avatar" placeholder="图片 URL" />
                </NFormItem>
                <NButton type="primary" :loading="saving" @click="saveProfile">保存资料</NButton>
              </NForm>
            </NTabPane>

            <NTabPane name="password" tab="修改密码">
              <NForm label-placement="top" style="max-width: 480px; margin-top: 8px">
                <NFormItem label="当前密码">
                  <NInput v-model:value="passwordForm.oldPassword" type="password" show-password-on="click" />
                </NFormItem>
                <NFormItem label="新密码">
                  <NInput v-model:value="passwordForm.newPassword" type="password" show-password-on="click" />
                </NFormItem>
                <NFormItem label="确认新密码">
                  <NInput v-model:value="passwordForm.confirmPassword" type="password" show-password-on="click" />
                </NFormItem>
                <NButton type="primary" :loading="passwordSaving" @click="savePassword">更新密码</NButton>
              </NForm>
            </NTabPane>

            <NTabPane name="settings" tab="布局设置">
              <NSpace vertical :size="12" style="margin-top: 8px">
                <NText strong>主题模式</NText>
                <NText depth="3">选择界面配色方案，设置会保存在本地浏览器。</NText>
                <NRadioGroup :value="theme.mode" @update:value="setTheme">
                  <NRadioButton
                    v-for="option in themeOptions"
                    :key="option.value"
                    :value="option.value"
                    :label="option.label"
                  />
                </NRadioGroup>
                <NText strong style="margin-top: 16px">主题色</NText>
                <div class="color-row">
                  <button
                    v-for="item in THEME_COLORS"
                    :key="item.color"
                    class="color-dot"
                    :class="{ active: theme.primaryColor === item.color }"
                    :style="{ background: item.color }"
                    :title="item.name"
                    @click="theme.setPrimaryColor(item.color)"
                  />
                </div>
              </NSpace>
            </NTabPane>
          </NTabs>
        </NCard>
      </NGi>
    </NGrid>
  </PageShell>
</template>

<style scoped>
.color-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.color-dot {
  width: 24px;
  height: 24px;
  border: 2px solid transparent;
  border-radius: 4px;
  cursor: pointer;
}

.color-dot.active {
  box-shadow: 0 0 0 2px #fff, 0 0 0 4px currentColor;
}
</style>
