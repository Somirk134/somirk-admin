<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCheckbox,
  NConfigProvider,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NModal,
  NSpace,
  NTooltip,
  useMessage
} from 'naive-ui'
import type { FormInst, FormRules } from 'naive-ui'
import { AppsOutline, GridOutline, LockClosedOutline, PersonOutline } from '@vicons/ionicons5'
import { authPageThemeOverrides } from '@/theme/auth-page'
import { captureAuthTokenFromUrl } from '@/utils/auth-token'
import { login, prepareAuthenticatedSession } from '@/api/client'
import { authApi, type OAuthProvider } from '@/api/auth'
import { mockLogin } from '@/mocks/auth'
import { useMock } from '@/mocks/dispatch'
import { useSiteStore } from '@/stores/site'
import SliderCaptcha from '@/components/SliderCaptcha.vue'

/** classic = Mars 经典分栏（居中卡片） | split = Mars 左右分栏（全屏 6:4） */
type LoginLayout = 'classic' | 'split'

const LOGIN_LAYOUT_KEY = 'somirk-login-layout'
const router = useRouter()
const route = useRoute()
const message = useMessage()
const site = useSiteStore()
const formRef = ref<FormInst | null>(null)
const loading = ref(false)
const rememberMe = ref(true)
const showRememberMe = ref(true)
const captchaEnabled = ref(true)
const captchaType = ref('image')
const layout = ref<LoginLayout>('classic')
const captchaId = ref('')
const captchaImage = ref('')
const captchaSlider = ref('')
const captchaSliderY = ref(40)
const captchaLoading = ref(false)
const smsSending = ref(false)
const smsCooldown = ref(0)
const sliderValue = ref(0)
const sliderVerified = ref(false)
const sliderChecking = ref(false)
const sliderModalOpen = ref(false)
const sliderCaptchaRef = ref<{ failShake: () => void; reset: () => void } | null>(null)
const oauthProviders = ref<OAuthProvider[]>([])
let smsTimer: ReturnType<typeof setInterval> | null = null

const form = ref({
  username: 'admin',
  password: 'Somirk@2026',
  phone: '',
  captcha: ''
})

const isSlider = computed(() => captchaEnabled.value && captchaType.value === 'slider')
const isSms = computed(() => captchaEnabled.value && captchaType.value === 'sms')
const isImage = computed(() => captchaEnabled.value && captchaType.value === 'image')

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captcha: [{
    validator: (_rule, value: string) => {
      if (!captchaEnabled.value) return true
      if (isSlider.value) {
        if (!sliderVerified.value) return new Error('请先完成安全验证')
        return true
      }
      if (!value) return new Error(isSms.value ? '请输入短信验证码' : '请输入验证码')
      return true
    },
    trigger: 'blur'
  }]
}

const layouts = [
  { key: 'classic' as const, name: '经典分栏', icon: GridOutline },
  { key: 'split' as const, name: '左右分栏', icon: AppsOutline }
]

onMounted(async () => {
  const saved = localStorage.getItem(LOGIN_LAYOUT_KEY) as LoginLayout | null
  if (saved === 'split' || saved === 'classic') {
    layout.value = saved
  }
  document.documentElement.style.overflow = 'hidden'
  document.body.style.overflow = 'hidden'
  await site.loadFromConfig()

  if (route.query.oauth === 'ok') {
    try {
      captureAuthTokenFromUrl()
      await prepareAuthenticatedSession()
      message.success('第三方登录成功')
      await router.replace('/')
    } catch (error) {
      message.error(error instanceof Error ? error.message : '登录状态加载失败')
    }
    return
  }

  try {
    const config = await authApi.loginConfig()
    captchaEnabled.value = config.captchaEnabled !== false
    captchaType.value = (config.captchaType || 'image').toLowerCase()
    showRememberMe.value = config.rememberMe !== false
    rememberMe.value = config.rememberMe !== false
  } catch {
    // keep defaults
  }

  try {
    const providers = await authApi.oauthProviders()
    oauthProviders.value = providers.filter(item => item.enabled)
  } catch {
    oauthProviders.value = []
  }

  if (captchaEnabled.value && captchaType.value === 'image') {
    await refreshCaptcha()
  }
})

onUnmounted(() => {
  document.documentElement.style.overflow = ''
  document.body.style.overflow = ''
  if (smsTimer) clearInterval(smsTimer)
})

async function refreshCaptcha() {
  form.value.captcha = ''
  sliderValue.value = 0
  sliderVerified.value = false
  captchaSlider.value = ''
  captchaImage.value = ''
  if (!captchaEnabled.value || captchaType.value === 'sms') return
  captchaLoading.value = true
  try {
    const captcha = await authApi.captcha({ type: captchaType.value })
    captchaId.value = captcha.captchaId
    captchaImage.value = captcha.imageBase64 || ''
    captchaSlider.value = captcha.sliderBase64 || ''
    captchaSliderY.value = captcha.sliderY ?? 40
    if (captcha.type) captchaType.value = captcha.type
    if (captchaType.value === 'slider' && (!captchaImage.value || !captchaSlider.value)) {
      message.error('滑块验证码数据不完整，请重启后端后刷新')
    }
  } catch (error) {
    message.error(error instanceof Error ? error.message : '验证码加载失败')
  } finally {
    captchaLoading.value = false
  }
}

async function openSliderVerify() {
  if (!form.value.username.trim()) {
    message.warning('请先输入用户名')
    return
  }
  if (!form.value.password) {
    message.warning('请先输入密码')
    return
  }
  sliderVerified.value = false
  sliderValue.value = 0
  sliderModalOpen.value = true
  await refreshCaptcha()
  sliderCaptchaRef.value?.reset()
}

function onSliderChange(value: number) {
  sliderValue.value = value
  form.value.captcha = String(Math.round(value))
}

async function onSliderConfirm(value: number) {
  if (sliderChecking.value || sliderVerified.value) return
  sliderValue.value = value
  form.value.captcha = String(Math.round(value))
  if (value <= 8) {
    sliderCaptchaRef.value?.failShake()
    message.warning('请拖动滑块完成拼图')
    return
  }
  if (!captchaId.value) {
    message.error('验证码已失效，请刷新后重试')
    await refreshCaptcha()
    sliderCaptchaRef.value?.reset()
    return
  }
  sliderChecking.value = true
  try {
    await authApi.checkSliderCaptcha({ captchaId: captchaId.value, x: Math.round(value) })
    sliderVerified.value = true
    sliderModalOpen.value = false
    message.success('安全验证通过')
  } catch (error) {
    sliderCaptchaRef.value?.failShake()
    message.error(error instanceof Error ? error.message : '验证失败，请重试')
    window.setTimeout(() => {
      void refreshCaptcha()
    }, 300)
  } finally {
    sliderChecking.value = false
  }
}

function closeSliderModal() {
  sliderModalOpen.value = false
  if (!sliderVerified.value) {
    sliderValue.value = 0
    form.value.captcha = ''
    sliderCaptchaRef.value?.reset()
  }
}

async function sendSmsCode() {
  if (!form.value.phone.trim()) {
    message.warning('请输入手机号')
    return
  }
  smsSending.value = true
  try {
    const captcha = await authApi.sendSmsCaptcha(form.value.phone.trim())
    captchaId.value = captcha.captchaId
    message.success('验证码已发送')
    smsCooldown.value = 60
    if (smsTimer) clearInterval(smsTimer)
    smsTimer = setInterval(() => {
      smsCooldown.value -= 1
      if (smsCooldown.value <= 0 && smsTimer) {
        clearInterval(smsTimer)
        smsTimer = null
      }
    }, 1000)
  } catch (error) {
    message.error(error instanceof Error ? error.message : '短信发送失败')
  } finally {
    smsSending.value = false
  }
}

async function startOAuth(provider: string) {
  try {
    const redirectUri = `${window.location.origin}/login`
    const result = await authApi.oauthAuthorize(provider, redirectUri)
    window.location.href = result.authorizeUrl
  } catch (error) {
    message.error(error instanceof Error ? error.message : '无法发起第三方登录')
  }
}

function setLayout(mode: LoginLayout) {
  layout.value = mode
  localStorage.setItem(LOGIN_LAYOUT_KEY, mode)
}

function goRegister() {
  router.push('/register')
}

async function submit() {
  if (isSlider.value) {
    if (!sliderVerified.value) {
      message.warning('请先完成安全验证')
      await openSliderVerify()
      return
    }
    form.value.captcha = String(Math.round(sliderValue.value))
  }
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    if (useMock()) {
      await new Promise(resolve => setTimeout(resolve, 400))
      mockLogin(form.value.username, form.value.password)
    } else {
      await login(
        form.value.username,
        form.value.password,
        captchaEnabled.value
          ? { captchaId: captchaId.value, captcha: form.value.captcha }
          : undefined
      )
    }
    message.success('登录成功')
    await router.push('/')
  } catch (error) {
    message.error(error instanceof Error ? error.message : '登录失败')
    if (isSlider.value) {
      sliderVerified.value = false
      sliderModalOpen.value = false
      sliderCaptchaRef.value?.failShake()
    }
    if (captchaType.value === 'image') {
      await refreshCaptcha()
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <NConfigProvider :theme="null" :theme-overrides="authPageThemeOverrides">
    <div class="login-page" :class="`layout-${layout}`">
    <div class="style-switcher">
      <NTooltip v-for="item in layouts" :key="item.key" placement="bottom">
        <template #trigger>
          <button
            type="button"
            class="style-option"
            :class="{ active: layout === item.key }"
            :aria-label="item.name"
            @click="setLayout(item.key)"
          >
            <NIcon size="18" :component="item.icon" />
          </button>
        </template>
        {{ item.name }}
      </NTooltip>
    </div>

    <div v-if="layout === 'split'" class="split-bg" />

    <div class="login-container" :class="{ 'is-split': layout === 'split' }">
      <aside class="login-banner">
        <div class="banner-content">
            <div class="banner-logo">
            <div class="logo-icon">{{ (site.siteName || 'S').slice(0, 1).toUpperCase() }}</div>
            <span class="logo-text">{{ site.siteName }}</span>
          </div>
          <h1 class="banner-title">开箱即用的后台脚手架</h1>
          <p class="banner-desc">{{ site.siteDescription || 'Vue 3 + Naive UI，fork 即用，按需裁剪' }}</p>
          <div class="banner-features">
            <div class="feature-item"><span class="feature-dot" />RBAC 与动态菜单</div>
            <div class="feature-item"><span class="feature-dot" />系统模块开箱即用</div>
            <div class="feature-item"><span class="feature-dot" />结构清晰，方便二开</div>
          </div>
        </div>
        <div class="banner-decoration" aria-hidden="true">
          <div class="decoration-circle circle-1" />
          <div class="decoration-circle circle-2" />
          <div class="decoration-circle circle-3" />
        </div>
      </aside>

      <main class="login-form-wrapper">
          <div class="login-form">
            <h2 class="form-title">欢迎回来</h2>
            <p class="form-subtitle">请输入您的账号信息登录系统</p>

            <NForm ref="formRef" :model="form" :rules="rules" size="large" label-placement="top">
              <NFormItem path="username" label="用户名">
                <NInput
                  v-model:value="form.username"
                  placeholder="请输入用户名"
                  :maxlength="50"
                  @keyup.enter="submit"
                >
                  <template #prefix>
                    <NIcon :component="PersonOutline" />
                  </template>
                </NInput>
              </NFormItem>

              <NFormItem path="password" label="密码">
                <NInput
                  v-model:value="form.password"
                  type="password"
                  placeholder="请输入密码"
                  show-password-on="click"
                  :maxlength="50"
                  @keyup.enter="submit"
                >
                  <template #prefix>
                    <NIcon :component="LockClosedOutline" />
                  </template>
                </NInput>
              </NFormItem>

              <NFormItem v-if="isImage" path="captcha" label="验证码">
                <div class="captcha-row">
                  <NInput
                    v-model:value="form.captcha"
                    placeholder="请输入验证码"
                    :maxlength="6"
                    @keyup.enter="submit"
                  />
                  <button type="button" class="captcha-img" title="点击刷新" :disabled="captchaLoading" @click="refreshCaptcha">
                    <img v-if="captchaImage" :src="captchaImage" alt="验证码" />
                    <span v-else>{{ captchaLoading ? '加载中' : '刷新' }}</span>
                  </button>
                </div>
              </NFormItem>

              <NFormItem v-else-if="isSlider" path="captcha" :show-label="false">
                <div class="slider-verify-row">
                  <span class="slider-verify-hint" :class="{ 'is-done': sliderVerified }">
                    {{ sliderVerified ? '安全验证已通过' : '登录前需完成安全验证' }}
                  </span>
                  <NButton
                    size="small"
                    :type="sliderVerified ? 'default' : 'primary'"
                    :ghost="sliderVerified"
                    @click="openSliderVerify"
                  >
                    {{ sliderVerified ? '重新验证' : '去验证' }}
                  </NButton>
                </div>
              </NFormItem>

              <template v-else-if="isSms">
                <NFormItem label="手机号">
                  <div class="captcha-row">
                    <NInput v-model:value="form.phone" placeholder="请输入手机号" :maxlength="11" />
                    <NButton
                      :loading="smsSending"
                      :disabled="smsCooldown > 0"
                      @click="sendSmsCode"
                    >
                      {{ smsCooldown > 0 ? `${smsCooldown}s` : '获取验证码' }}
                    </NButton>
                  </div>
                </NFormItem>
                <NFormItem path="captcha" label="短信验证码">
                  <NInput
                    v-model:value="form.captcha"
                    placeholder="请输入短信验证码"
                    :maxlength="6"
                    @keyup.enter="submit"
                  />
                </NFormItem>
              </template>

              <NFormItem :show-label="false">
                <div class="login-options">
                  <NCheckbox v-if="showRememberMe" v-model:checked="rememberMe">记住我</NCheckbox>
                  <a class="register-link" href="javascript:void(0)" @click.prevent="goRegister">没有账号？立即注册</a>
                </div>
              </NFormItem>

              <NFormItem :show-label="false" :show-feedback="false">
                <NButton type="primary" block :loading="loading" @click="submit">登 录</NButton>
              </NFormItem>

              <div v-if="oauthProviders.length" class="oauth-section">
                <div class="oauth-divider"><span>第三方登录</span></div>
                <NSpace justify="center">
                  <NButton
                    v-for="item in oauthProviders"
                    :key="item.provider"
                    quaternary
                    @click="startOAuth(item.provider)"
                  >
                    {{ item.label }}
                  </NButton>
                </NSpace>
              </div>
            </NForm>
          </div>
      </main>
    </div>

    <footer class="login-footer">
      <span>{{ site.copyright || `© ${new Date().getFullYear()} Somirk Admin` }}</span>
      <span v-if="site.icp" style="margin-left: 12px">{{ site.icp }}</span>
    </footer>

    <NModal
      v-model:show="sliderModalOpen"
      preset="card"
      title="安全验证"
      :style="{ width: 'min(420px, calc(100vw - 32px))' }"
      :mask-closable="false"
      :closable="true"
      @after-leave="closeSliderModal"
    >
      <p class="slider-modal-tip">请拖动滑块，将拼图对准缺口（松手后由服务端校验）</p>
      <SliderCaptcha
        ref="sliderCaptchaRef"
        :background="captchaImage"
        :piece="captchaSlider"
        :piece-y="captchaSliderY"
        :loading="captchaLoading || sliderChecking"
        @change="onSliderChange"
        @confirm="onSliderConfirm"
        @refresh="refreshCaptcha"
      />
    </NModal>
    </div>
  </NConfigProvider>
</template>

<style scoped>
/* ---- 对齐 Mars-Admin：整页锁高，禁止滚动 ---- */
.login-page {
  height: 100dvh;
  max-height: 100dvh;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

.layout-classic {
  background: linear-gradient(135deg, #f9fafb 0%, #e5e7eb 100%);
  padding: 20px;
}

.layout-split {
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #0f172a 100%);
}

.split-bg {
  position: absolute;
  inset: 0;
}

.style-switcher {
  position: fixed;
  top: 20px;
  right: 20px;
  z-index: 100;
  display: flex;
  gap: 8px;
  padding: 8px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(10px);
}

.style-option {
  width: 36px;
  height: 36px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #666;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.style-option:hover {
  background: #f0f0f0;
  color: #333;
}

.style-option.active {
  background: #111827;
  color: #fff;
}

.login-container {
  display: flex;
  width: 100%;
  max-width: 1000px;
  height: min(600px, calc(100dvh - 72px));
  max-height: calc(100dvh - 72px);
  min-height: 0;
  background: #fff;
  border-radius: 24px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  position: relative;
  z-index: 1;
  flex-shrink: 0;
}

.login-container.is-split {
  position: fixed;
  inset: 0;
  z-index: 2;
  width: 100%;
  max-width: 100vw;
  height: 100dvh;
  max-height: 100dvh;
  border-radius: 0;
  box-shadow: none;
  margin: 0;
}

.login-container.is-split .login-banner {
  flex: 1.2;
  border-radius: 0;
}

.login-container.is-split .login-form-wrapper {
  flex: 0.8;
  border-radius: 0;
  background: #fff;
}

.login-banner {
  flex: 1;
  padding: 48px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #111827 0%, #1f2937 100%);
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
  border-radius: 12px;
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
  color: #fff;
}

.banner-title {
  font-size: 36px;
  font-weight: 700;
  color: #fff;
  margin: 0 0 16px;
  line-height: 1.25;
}

.banner-desc {
  font-size: 16px;
  color: #d9dbdd;
  margin: 0 0 40px;
  line-height: 1.6;
}

.banner-features {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 15px;
  color: #d1d5db;
}

.feature-dot {
  width: 6px;
  height: 6px;
  background: currentColor;
  border-radius: 50%;
  flex-shrink: 0;
  opacity: 0.6;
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

.login-form-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 32px;
  background: #fff;
  min-height: 0;
  overflow: hidden;
}

.login-form {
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
  margin: 0 0 24px;
  line-height: 1.5;
}

.login-form :deep(.n-form-item) {
  margin-bottom: 18px;
}

.login-form :deep(.n-form-item-label) {
  font-weight: 500;
  color: #374151;
}

.login-form :deep(.n-input) {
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
  --n-caret-color: #111827;
}

.login-form :deep(.n-input .n-input__prefix),
.login-form :deep(.n-input .n-input__suffix) {
  color: #9ca3af;
}

.login-form :deep(.n-button) {
  --n-height: 40px;
  --n-border-radius: 8px;
  font-weight: 600;
  font-size: 14px;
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

.captcha-img img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: inherit;
}

.captcha-img {
  flex-shrink: 0;
  width: 112px;
  height: 40px;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  background: #f9fafb;
  cursor: pointer;
  font-size: 18px;
  font-weight: 700;
  font-family: 'Courier New', Courier, monospace;
  letter-spacing: 4px;
  color: #1e40af;
  transition: opacity 0.2s;
}

.captcha-img:hover {
  opacity: 0.85;
}

.slider-verify-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f9fafb;
  border: 1px solid #e5e7eb;
}

.slider-verify-hint {
  font-size: 13px;
  color: #6b7280;
}

.slider-verify-hint.is-done {
  color: #059669;
  font-weight: 500;
}

.slider-modal-tip {
  margin: 0 0 12px;
  font-size: 13px;
  color: #6b7280;
}

.oauth-section {
  margin-top: 8px;
}

.oauth-divider {
  display: flex;
  align-items: center;
  margin: 12px 0;
  color: #bfbfbf;
  font-size: 12px;
}

.oauth-divider::before,
.oauth-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: #f0f0f0;
}

.oauth-divider span {
  padding: 0 12px;
}

.login-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.register-link {
  color: #111827;
  font-size: 14px;
  text-decoration: none;
  white-space: nowrap;
}

.register-link:hover {
  text-decoration: underline;
}

.login-footer {
  position: absolute;
  bottom: 24px;
  left: 0;
  right: 0;
  text-align: center;
  color: #6b7280;
  font-size: 13px;
  z-index: 3;
}

.layout-split .login-footer {
  color: rgba(255, 255, 255, 0.5);
}

@media (max-width: 960px) {
  .login-page {
    height: 100dvh;
    overflow: hidden;
  }

  .login-container,
  .login-container.is-split {
    position: relative;
    inset: auto;
    flex-direction: column;
    width: calc(100% - 32px);
    max-width: 400px;
    height: min(640px, calc(100dvh - 48px));
    max-height: calc(100dvh - 48px);
    border-radius: 24px;
    box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.1);
    overflow: hidden;
  }

  .login-container.is-split .login-banner {
    flex: none;
    min-height: 300px;
    padding: 40px 24px;
  }

  .login-container.is-split .login-form-wrapper {
    flex: 1;
    padding: 40px 24px;
  }

  .login-banner {
    padding: 32px;
  }

  .banner-title {
    font-size: 24px;
  }

  .banner-features {
    display: none;
  }

  .login-form-wrapper {
    padding: 32px;
  }
}
</style>
