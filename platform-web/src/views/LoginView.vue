<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCheckbox,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  useMessage
} from 'naive-ui'
import type { FormInst, FormRules } from 'naive-ui'
import { LockClosedOutline, PersonOutline } from '@vicons/ionicons5'
import { login } from '@/api/client'
import { resetNavigationRoutes } from '@/router'
import { useNavigationStore } from '@/stores/navigation'
import { usePermissionStore } from '@/stores/permission'
import { useThemeStore } from '@/stores/theme'
import { adjustColor } from '@/theme/naive'

const router = useRouter()
const message = useMessage()
const navigation = useNavigationStore()
const permission = usePermissionStore()
const theme = useThemeStore()
const formRef = ref<FormInst | null>(null)
const loading = ref(false)
const error = ref('')
const rememberMe = ref(true)

const form = ref({
  username: 'admin',
  password: 'Somirk@2026'
})

const rules: FormRules = {
  username: { required: true, message: '请输入用户名', trigger: 'blur' },
  password: { required: true, message: '请输入密码', trigger: 'blur' }
}

const bannerStyle = computed(() => ({
  background: `linear-gradient(135deg, ${theme.primaryColor} 0%, ${adjustColor(theme.primaryColor, -30)} 100%)`
}))


async function submit() {
  error.value = ''
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    await login(form.value.username, form.value.password)
    navigation.reset()
    permission.reset()
    resetNavigationRoutes()
    message.success('登录成功')
    await router.replace('/')
  } catch (cause) {
    error.value = cause instanceof Error ? cause.message : '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-container">
      <div class="login-banner" :style="bannerStyle">
        <div class="banner-content">
          <div class="banner-logo">
            <div class="logo-icon">S</div>
            <span class="logo-text">Somirk Admin</span>
          </div>
          <h1 class="banner-title">企业级后台管理系统</h1>
          <p class="banner-desc">打造一款现代化后台管理平台</p>
          <div class="banner-features">
            <div class="feature-item"><span class="feature-dot" />RBAC 权限管理</div>
            <div class="feature-item"><span class="feature-dot" />高效开发体验</div>
            <div class="feature-item"><span class="feature-dot" />精美界面设计</div>
          </div>
        </div>
        <div class="banner-decoration">
          <div class="circle circle-1" />
          <div class="circle circle-2" />
          <div class="circle circle-3" />
        </div>
      </div>

      <div class="login-form-wrapper">
        <div class="login-form">
          <h2 class="form-title">欢迎回来</h2>
          <p class="form-subtitle">请输入您的账号信息登录系统</p>
          <p v-if="error" class="form-error">{{ error }}</p>

          <NForm ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
            <NFormItem path="username" label="用户名">
              <NInput v-model:value="form.username" placeholder="请输入用户名" :maxlength="50">
                <template #prefix>
                  <NIcon :component="PersonOutline" />
                </template>
              </NInput>
            </NFormItem>
            <NFormItem path="password" label="密码">
              <NInput
                v-model:value="form.password"
                type="password"
                show-password-on="click"
                placeholder="请输入密码"
                :maxlength="50"
              >
                <template #prefix>
                  <NIcon :component="LockClosedOutline" />
                </template>
              </NInput>
            </NFormItem>
            <NFormItem :show-label="false">
              <div class="login-options">
                <NCheckbox v-model:checked="rememberMe">记住我</NCheckbox>
              </div>
            </NFormItem>
            <NFormItem :show-label="false">
              <NButton type="primary" block :loading="loading" @click="submit">登 录</NButton>
            </NFormItem>
          </NForm>

          <p class="demo-tip">演示账号 admin / Somirk@2026</p>
        </div>
      </div>
    </div>
    <footer class="login-footer">© {{ new Date().getFullYear() }} Somirk Admin</footer>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f3f4f6;
}

.login-container {
  flex: 1;
  display: flex;
  max-width: 1100px;
  width: 100%;
  margin: auto;
  min-height: 560px;
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.12);
}

.login-banner {
  flex: 1.1;
  position: relative;
  display: flex;
  align-items: center;
  padding: 48px;
  color: #fff;
  overflow: hidden;
}

.banner-content {
  position: relative;
  z-index: 1;
}

.banner-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 32px;
}

.logo-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.2);
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 20px;
}

.logo-text {
  font-size: 20px;
  font-weight: 700;
}

.banner-title {
  margin: 0 0 12px;
  font-size: 32px;
  font-weight: 700;
  line-height: 1.2;
}

.banner-desc {
  margin: 0 0 28px;
  opacity: 0.9;
  font-size: 15px;
}

.banner-features {
  display: grid;
  gap: 12px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  opacity: 0.95;
}

.feature-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #fff;
  flex-shrink: 0;
}

.banner-decoration .circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}

.circle-1 { width: 320px; height: 320px; top: -80px; right: -80px; }
.circle-2 { width: 220px; height: 220px; bottom: -40px; left: -40px; }
.circle-3 { width: 140px; height: 140px; top: 50%; right: 20%; }

.login-form-wrapper {
  flex: 0.9;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
}

.login-form {
  width: 100%;
  max-width: 360px;
}

.form-title {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
  color: #111827;
}

.form-subtitle {
  margin: 0 0 24px;
  color: #6b7280;
  font-size: 14px;
}

.form-error {
  margin: 0 0 16px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fef2f2;
  color: #dc2626;
  font-size: 13px;
}

.login-options {
  width: 100%;
}

.demo-tip {
  margin: 16px 0 0;
  text-align: center;
  color: #9ca3af;
  font-size: 13px;
}

.login-footer {
  text-align: center;
  padding: 20px;
  color: #9ca3af;
  font-size: 13px;
}

@media (max-width: 900px) {
  .login-container {
    flex-direction: column;
    margin: 16px;
    min-height: auto;
  }

  .login-banner {
    padding: 32px 24px;
  }

  .banner-features {
    display: none;
  }
}
</style>
