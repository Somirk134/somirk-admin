<script setup lang="ts">
import { onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  NButton,
  NCheckbox,
  NConfigProvider,
  NEmpty,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  useMessage
} from 'naive-ui'
import type { FormInst, FormRules } from 'naive-ui'
import { LockClosedOutline, PersonOutline } from '@vicons/ionicons5'
import { authApi } from '@/api/auth'
import { authPageThemeOverrides } from '@/theme/auth-page'
import { useSiteStore } from '@/stores/site'

const registerThemeOverrides = {
  ...authPageThemeOverrides,
  Form: {
    ...authPageThemeOverrides.Form,
    labelHeightLarge: '20px',
    labelPaddingVertical: '0 0 4px',
    feedbackHeightLarge: '0',
    feedbackPadding: '0'
  }
}

const CHARSET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'

const router = useRouter()
const message = useMessage()
const site = useSiteStore()
const formRef = ref<FormInst | null>(null)
const loading = ref(false)
const agreeTerms = ref(false)
const registerEnabled = ref(true)
const captchaCode = ref(createCaptcha())

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  captcha: ''
})

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: ['blur', 'change'] },
    {
      validator: (_rule, value: string) => {
        const len = value?.length ?? 0
        if (len < 6 || len > 32) return new Error('密码长度为 6-32 位')
        return true
      },
      trigger: ['blur', 'change']
    }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: ['blur', 'change'] },
    {
      validator: (_rule, value: string) =>
        value === form.password ? true : new Error('两次输入的密码不一致'),
      trigger: ['blur', 'change']
    }
  ],
  captcha: [{ required: true, message: '请输入验证码', trigger: ['blur', 'change'] }]
}

const features = ['快速注册，即刻体验', '开源脚手架，自由二开', '用户名即显示名称']

function createCaptcha() {
  return Array.from({ length: 4 }, () => CHARSET[Math.floor(Math.random() * CHARSET.length)]).join('')
}

function refreshCaptcha() {
  captchaCode.value = createCaptcha()
  form.captcha = ''
}

/** 兼容浏览器自动填充未同步到 v-model 的情况 */
function syncAutofillValues() {
  const inputs = document.querySelectorAll<HTMLInputElement>('.register-form input')
  inputs.forEach(input => {
    if (!input.value) return
    if (input.type === 'password') {
      const passwordInputs = document.querySelectorAll<HTMLInputElement>('.register-form input[type="password"]')
      if (passwordInputs[0] === input) form.password = input.value
      if (passwordInputs[1] === input) form.confirmPassword = input.value
      return
    }
    if (input.autocomplete?.includes('username') || input.placeholder.includes('用户名')) {
      form.username = input.value
    }
  })
}

async function submit() {
  if (!registerEnabled.value) {
    message.warning('系统暂未开放注册')
    return
  }
  if (!agreeTerms.value) {
    message.warning('请先同意用户协议和隐私政策')
    return
  }

  syncAutofillValues()

  try {
    await formRef.value?.validate()
  } catch {
    message.warning('请检查表单填写是否正确')
    return
  }

  const password = form.password.trim()
  const username = form.username.trim()
  if (!password) {
    message.warning('请输入密码')
    return
  }

  if (form.captcha.toUpperCase() !== captchaCode.value) {
    message.error('验证码错误')
    refreshCaptcha()
    return
  }

  loading.value = true
  try {
    const result = await authApi.register({ username, password })
    if (result === 'needAudit') {
      message.success('注册成功，请等待管理员审核通过后再登录')
    } else {
      message.success('注册成功，请登录')
    }
    router.push('/login')
  } catch (error) {
    message.error(error instanceof Error ? error.message : '注册失败')
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

function goLogin() {
  router.push('/login')
}

onMounted(async () => {
  document.documentElement.style.overflow = 'hidden'
  document.body.style.overflow = 'hidden'
  await site.loadFromConfig()
  try {
    const config = await authApi.registerConfig()
    registerEnabled.value = config.enabled !== false
  } catch {
    registerEnabled.value = true
  }
})

onUnmounted(() => {
  document.documentElement.style.overflow = ''
  document.body.style.overflow = ''
})
</script>

<template>
  <NConfigProvider :theme="null" :theme-overrides="registerThemeOverrides">
    <div class="register-page">
      <div class="register-container">
        <aside class="register-banner">
          <div class="banner-content">
            <div class="banner-logo">
              <div class="logo-icon">{{ (site.siteName || 'S').slice(0, 1).toUpperCase() }}</div>
              <span class="logo-text">{{ site.siteName }}</span>
            </div>
            <h1 class="banner-title">加入我们</h1>
            <p class="banner-desc">创建账号，开始搭建你的后台项目</p>
            <ul class="banner-features">
              <li v-for="item in features" :key="item">{{ item }}</li>
            </ul>
          </div>
          <div class="banner-decoration" aria-hidden="true">
            <div class="decoration-circle circle-1" />
            <div class="decoration-circle circle-2" />
            <div class="decoration-circle circle-3" />
          </div>
        </aside>

        <main class="register-form-wrapper">
          <div class="register-form">
            <template v-if="!registerEnabled">
              <NEmpty description="系统暂未开放注册">
                <template #extra>
                  <NButton type="primary" @click="goLogin">返回登录</NButton>
                </template>
              </NEmpty>
            </template>
            <template v-else>
            <h2 class="form-title">用户注册</h2>
            <p class="form-subtitle">填写信息完成注册，用户名即显示名称</p>

            <NForm ref="formRef" class="register-form" :model="form" :rules="rules" size="large" label-placement="top" @submit.prevent="submit">
              <NFormItem path="username" label="用户名" :show-feedback="false">
                <NInput
                  v-model:value="form.username"
                  placeholder="4-20 位字母数字下划线"
                  autocomplete="username"
                  :maxlength="20"
                >
                  <template #prefix>
                    <NIcon :component="PersonOutline" />
                  </template>
                </NInput>
              </NFormItem>

              <NFormItem path="password" label="密码" :show-feedback="false">
                <NInput
                  v-model:value="form.password"
                  type="password"
                  placeholder="请输入密码"
                  autocomplete="new-password"
                  show-password-on="click"
                  :maxlength="32"
                  @update:value="value => { form.password = value }"
                >
                  <template #prefix>
                    <NIcon :component="LockClosedOutline" />
                  </template>
                </NInput>
              </NFormItem>

              <NFormItem path="confirmPassword" label="确认密码" :show-feedback="false">
                <NInput
                  v-model:value="form.confirmPassword"
                  type="password"
                  placeholder="请再次输入密码"
                  autocomplete="new-password"
                  show-password-on="click"
                  :maxlength="32"
                  @update:value="value => { form.confirmPassword = value }"
                >
                  <template #prefix>
                    <NIcon :component="LockClosedOutline" />
                  </template>
                </NInput>
              </NFormItem>

              <NFormItem path="captcha" label="验证码" :show-feedback="false">
                <div class="captcha-row">
                  <NInput v-model:value="form.captcha" placeholder="请输入验证码" :maxlength="6" />
                  <button type="button" class="captcha-img" title="点击刷新" @click="refreshCaptcha">
                    {{ captchaCode }}
                  </button>
                </div>
              </NFormItem>

              <NFormItem :show-label="false" :show-feedback="false">
                <NCheckbox v-model:checked="agreeTerms">
                  我已阅读并同意
                  <a class="link" href="javascript:void(0)" @click.prevent>《用户协议》</a>
                  和
                  <a class="link" href="javascript:void(0)" @click.prevent>《隐私政策》</a>
                </NCheckbox>
              </NFormItem>

              <NFormItem :show-label="false" :show-feedback="false">
                <NButton type="primary" block :loading="loading" :disabled="!agreeTerms" attr-type="submit">
                  注 册
                </NButton>
              </NFormItem>
            </NForm>

            <div class="register-footer">
              <span>已有账号？</span>
              <a class="login-link" href="javascript:void(0)" @click.prevent="goLogin">立即登录</a>
            </div>
            </template>
          </div>
        </main>
      </div>

      <footer class="page-footer">
        <span>{{ site.copyright || `© ${new Date().getFullYear()} Somirk Admin` }}</span>
      </footer>
    </div>
  </NConfigProvider>
</template>

<style scoped>
.register-page {
  height: 100dvh;
  max-height: 100dvh;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f9fafb 0%, #e5e7eb 100%);
  padding: 20px;
  position: relative;
  overflow: hidden;
}

.register-container {
  display: flex;
  width: 100%;
  max-width: 1000px;
  height: min(660px, calc(100dvh - 72px));
  max-height: calc(100dvh - 72px);
  background: #fff;
  border-radius: 24px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  z-index: 1;
  flex-shrink: 0;
}

.register-banner {
  flex: 1;
  padding: 48px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #111827 0%, #1f2937 100%);
  color: #fff;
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
  width: 48px;
  height: 48px;
  background: #fff;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #111827;
  font-size: 24px;
  font-weight: 700;
}

.logo-text {
  font-size: 24px;
  font-weight: 700;
}

.banner-title {
  font-size: 30px;
  font-weight: 700;
  margin: 0 0 12px;
  line-height: 1.3;
}

.banner-desc {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.78);
  margin: 0 0 28px;
  line-height: 1.6;
}

.banner-features {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 14px;
}

.banner-features li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.88);
}

.banner-features li::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.6);
  flex-shrink: 0;
}

.banner-decoration {
  position: absolute;
  inset: 0;
}

.decoration-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.03);
}

.circle-1 { width: 400px; height: 400px; top: -100px; right: -100px; }
.circle-2 { width: 300px; height: 300px; bottom: -50px; left: -50px; }
.circle-3 { width: 200px; height: 200px; top: 50%; left: 50%; transform: translate(-50%, -50%); }

.register-form-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 36px 40px;
  overflow: hidden;
}

.register-form {
  width: 100%;
  max-width: 320px;
}

.form-title {
  font-size: 24px;
  font-weight: 700;
  color: #111827;
  margin: 0 0 6px;
}

.form-subtitle {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 20px;
  line-height: 1.5;
}

.register-form :deep(.n-form-item) {
  margin-bottom: 12px;
}

.register-form :deep(.n-form-item-label) {
  font-weight: 500;
  color: #374151;
  font-size: 13px;
  padding-bottom: 2px !important;
  min-height: 20px;
}

.register-form :deep(.n-form-item-feedback-wrapper) {
  display: none;
}

.register-form :deep(.n-input) {
  --n-height: 40px;
  --n-border-radius: 8px;
  --n-color: #fff;
  --n-color-focus: #fff;
  --n-text-color: #333639;
  --n-placeholder-color: #c2c2c2;
  --n-border: 1px solid #e0e0e6;
  --n-border-hover: 1px solid #d4d4d8;
  --n-border-focus: 1px solid #111827;
  --n-box-shadow-focus: 0 0 0 2px rgba(17, 24, 39, 0.08);
}

.register-form :deep(.n-input .n-input__input-el) {
  height: 40px;
  font-size: 14px;
}

.register-form :deep(.n-button) {
  --n-height: 40px;
  --n-border-radius: 8px;
  font-weight: 600;
  font-size: 14px;
}

.register-form :deep(.n-checkbox) {
  font-size: 13px;
  line-height: 1.45;
  align-items: flex-start;
}

.register-form :deep(.n-checkbox .n-checkbox__label) {
  white-space: normal;
}

.captcha-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.captcha-row :deep(.n-input) {
  flex: 1;
}

.captcha-img {
  flex-shrink: 0;
  width: 112px;
  height: 40px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f9fafb;
  cursor: pointer;
  font-size: 18px;
  font-weight: 700;
  font-family: 'Courier New', Courier, monospace;
  letter-spacing: 4px;
  color: #1e40af;
}

.captcha-img:hover {
  opacity: 0.85;
}

.link {
  color: #111827;
  text-decoration: none;
}

.link:hover {
  text-decoration: underline;
}

.register-footer {
  text-align: center;
  margin-top: 10px;
  font-size: 13px;
  color: #6b7280;
}

.login-link {
  color: #111827;
  font-weight: 500;
  text-decoration: none;
  margin-left: 4px;
}

.login-link:hover {
  text-decoration: underline;
}

.page-footer {
  position: absolute;
  bottom: 20px;
  left: 0;
  right: 0;
  text-align: center;
  color: #9ca3af;
  font-size: 13px;
}

@media (max-width: 768px) {
  .register-container {
    flex-direction: column;
    width: calc(100% - 32px);
    max-width: 400px;
    height: min(640px, calc(100dvh - 48px));
    max-height: calc(100dvh - 48px);
  }

  .register-banner {
    flex: none;
    padding: 32px 24px;
  }

  .banner-title {
    font-size: 24px;
  }

  .banner-features {
    display: none;
  }

  .register-form-wrapper {
    padding: 20px 24px 24px;
    overflow: hidden;
  }
}
</style>
