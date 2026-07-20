<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { UploadCustomRequestOptions } from 'naive-ui'
import {
  NAvatar,
  NButton,
  NForm,
  NFormItem,
  NIcon,
  NInput,
  NSwitch,
  NTag,
  NUpload,
  useMessage
} from 'naive-ui'
import {
  CameraOutline,
  CheckmarkCircleOutline,
  LockClosedOutline,
  MailOutline,
  CallOutline,
  MoonOutline,
  PersonOutline,
  SunnyOutline,
  DesktopOutline,
  ColorPaletteOutline,
  ShieldCheckmarkOutline
} from '@vicons/ionicons5'
import PageShell from '@/components/PageShell.vue'
import { fileApi } from '@/api/integration'
import { profileApi, type UserProfile } from '@/api/profile'
import { useSessionStore } from '@/stores/session'
import { useThemeStore, type ThemeMode } from '@/stores/theme'
import { THEME_COLORS } from '@/theme/naive'

type SectionKey = 'profile' | 'security' | 'appearance'

const message = useMessage()
const session = useSessionStore()
const theme = useThemeStore()
const profile = ref<UserProfile | null>(null)
const activeSection = ref<SectionKey>('profile')
const saving = ref(false)
const passwordSaving = ref(false)
const avatarUploading = ref(false)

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

const sections: Array<{ key: SectionKey; label: string; desc: string; icon: typeof PersonOutline }> = [
  { key: 'profile', label: '基本资料', desc: '显示名称与联系方式', icon: PersonOutline },
  { key: 'security', label: '账号安全', desc: '修改登录密码', icon: LockClosedOutline },
  { key: 'appearance', label: '外观偏好', desc: '主题与布局选项', icon: ColorPaletteOutline }
]

const themeOptions: Array<{ label: string; value: ThemeMode; desc: string; icon: typeof SunnyOutline }> = [
  { label: '浅色', value: 'light', desc: '明亮清晰', icon: SunnyOutline },
  { label: '深色', value: 'dark', desc: '夜间护眼', icon: MoonOutline },
  { label: '跟随系统', value: 'system', desc: '自动切换', icon: DesktopOutline }
]

const avatarInitial = computed(() => {
  const name = form.value.displayName || profile.value?.username || '管'
  return name.slice(0, 1).toUpperCase()
})

const permissionCount = computed(() => session.session?.permissions?.length ?? 0)

const passwordStrength = computed(() => {
  const pwd = passwordForm.value.newPassword
  if (!pwd) return { score: 0, label: '', color: '' }
  let score = 0
  if (pwd.length >= 8) score += 1
  if (pwd.length >= 12) score += 1
  if (/[A-Z]/.test(pwd) && /[a-z]/.test(pwd)) score += 1
  if (/\d/.test(pwd)) score += 1
  if (/[^A-Za-z0-9]/.test(pwd)) score += 1
  if (score <= 2) return { score, label: '较弱', color: '#ef4444' }
  if (score <= 3) return { score, label: '一般', color: '#f59e0b' }
  return { score, label: '较强', color: '#10b981' }
})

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
  if (!passwordForm.value.oldPassword || !passwordForm.value.newPassword) {
    message.warning('请填写完整密码信息')
    return
  }
  if (passwordForm.value.newPassword.length < 8) {
    message.warning('新密码至少 8 位')
    return
  }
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

async function handleAvatarUpload({ file, onFinish, onError }: UploadCustomRequestOptions) {
  const raw = file.file as File | null
  if (!raw) {
    onError()
    return
  }
  if (raw.size > 2 * 1024 * 1024) {
    message.warning('头像请控制在 2MB 以内')
    onError()
    return
  }
  avatarUploading.value = true
  try {
    const res = await fileApi.upload(raw)
    form.value.avatar = res.url
    message.success('头像已上传，请保存资料生效')
    onFinish()
  } catch (cause) {
    message.error(cause instanceof Error ? cause.message : '头像上传失败')
    onError()
  } finally {
    avatarUploading.value = false
  }
}

function clearAvatar() {
  form.value.avatar = ''
}

onMounted(load)
</script>

<template>
  <PageShell>
    <div class="profile-page">
      <section class="profile-hero">
        <div class="hero-cover" />
        <div class="hero-body">
          <div class="hero-avatar-wrap">
            <NAvatar round :size="96" :src="form.avatar || undefined" class="hero-avatar" color="var(--primary-color, #1677ff)">
              {{ form.avatar ? undefined : avatarInitial }}
            </NAvatar>
            <NUpload
              :custom-request="handleAvatarUpload"
              :show-file-list="false"
              accept="image/png,image/jpeg,image/webp,image/gif"
              class="avatar-upload"
            >
              <button type="button" class="avatar-edit" :disabled="avatarUploading" title="更换头像">
                <NIcon size="16"><CameraOutline /></NIcon>
              </button>
            </NUpload>
          </div>

          <div class="hero-meta">
            <div class="hero-title-row">
              <h1 class="hero-name">{{ profile?.displayName ?? '加载中…' }}</h1>
              <NTag size="small" :bordered="false" type="success" round>
                <template #icon>
                  <NIcon :component="ShieldCheckmarkOutline" />
                </template>
                已登录
              </NTag>
            </div>
            <p class="hero-username">@{{ profile?.username ?? '—' }}</p>
            <div class="hero-chips">
              <span v-if="form.email" class="chip">
                <NIcon size="14"><MailOutline /></NIcon>
                {{ form.email }}
              </span>
              <span v-if="form.phone" class="chip">
                <NIcon size="14"><CallOutline /></NIcon>
                {{ form.phone }}
              </span>
              <span class="chip">
                <NIcon size="14"><CheckmarkCircleOutline /></NIcon>
                {{ permissionCount }} 项权限
              </span>
            </div>
          </div>
        </div>
      </section>

      <div class="profile-layout">
        <aside class="profile-nav">
          <button
            v-for="item in sections"
            :key="item.key"
            type="button"
            class="nav-item"
            :class="{ active: activeSection === item.key }"
            @click="activeSection = item.key"
          >
            <span class="nav-icon">
              <NIcon size="18" :component="item.icon" />
            </span>
            <span class="nav-text">
              <span class="nav-label">{{ item.label }}</span>
              <span class="nav-desc">{{ item.desc }}</span>
            </span>
          </button>
        </aside>

        <main class="profile-panel">
          <template v-if="activeSection === 'profile'">
            <header class="panel-header">
              <div>
                <h2>基本资料</h2>
                <p>更新对外展示的名称与联系信息</p>
              </div>
            </header>

            <NForm label-placement="top" class="panel-form" @submit.prevent="saveProfile">
              <div class="form-grid">
                <NFormItem label="显示名称" required>
                  <NInput v-model:value="form.displayName" placeholder="例如：管理员" maxlength="32" show-count />
                </NFormItem>
                <NFormItem label="用户名">
                  <NInput :value="profile?.username" disabled />
                </NFormItem>
                <NFormItem label="邮箱">
                  <NInput v-model:value="form.email" placeholder="name@example.com" />
                </NFormItem>
                <NFormItem label="手机号">
                  <NInput v-model:value="form.phone" placeholder="可选" />
                </NFormItem>
              </div>

              <NFormItem label="头像">
                <div class="avatar-field">
                  <NInput v-model:value="form.avatar" placeholder="图片 URL，或通过上方相机按钮上传" />
                  <NButton v-if="form.avatar" quaternary @click="clearAvatar">清除</NButton>
                </div>
              </NFormItem>

              <div class="panel-actions">
                <NButton type="primary" :loading="saving" attr-type="submit">保存资料</NButton>
              </div>
            </NForm>
          </template>

          <template v-else-if="activeSection === 'security'">
            <header class="panel-header">
              <div>
                <h2>账号安全</h2>
                <p>定期更换密码，建议包含大小写、数字与符号</p>
              </div>
            </header>

            <div class="security-tip">
              <NIcon size="18" :component="LockClosedOutline" />
              <span>修改成功后当前会话保持登录，下次登录请使用新密码。</span>
            </div>

            <NForm label-placement="top" class="panel-form password-form" @submit.prevent="savePassword">
              <NFormItem label="当前密码" required>
                <NInput
                  v-model:value="passwordForm.oldPassword"
                  type="password"
                  show-password-on="click"
                  placeholder="输入当前密码"
                />
              </NFormItem>
              <NFormItem label="新密码" required>
                <div class="pwd-field">
                  <NInput
                    v-model:value="passwordForm.newPassword"
                    type="password"
                    show-password-on="click"
                    placeholder="至少 8 位"
                  />
                  <div v-if="passwordForm.newPassword" class="pwd-strength">
                    <div class="pwd-bars">
                      <i
                        v-for="n in 4"
                        :key="n"
                        :style="{ background: passwordStrength.score >= n ? passwordStrength.color : undefined }"
                      />
                    </div>
                    <span :style="{ color: passwordStrength.color }">{{ passwordStrength.label }}</span>
                  </div>
                </div>
              </NFormItem>
              <NFormItem label="确认新密码" required>
                <NInput
                  v-model:value="passwordForm.confirmPassword"
                  type="password"
                  show-password-on="click"
                  placeholder="再次输入新密码"
                />
              </NFormItem>
              <div class="panel-actions">
                <NButton type="primary" :loading="passwordSaving" attr-type="submit">更新密码</NButton>
              </div>
            </NForm>
          </template>

          <template v-else>
            <header class="panel-header">
              <div>
                <h2>外观偏好</h2>
                <p>设置保存在本机浏览器，仅影响当前设备</p>
              </div>
            </header>

            <div class="pref-block">
              <h3 class="pref-title">主题模式</h3>
              <div class="theme-cards">
                <button
                  v-for="option in themeOptions"
                  :key="option.value"
                  type="button"
                  class="theme-card"
                  :class="{ active: theme.mode === option.value }"
                  @click="theme.setMode(option.value)"
                >
                  <span class="theme-card-icon">
                    <NIcon size="20" :component="option.icon" />
                  </span>
                  <span class="theme-card-label">{{ option.label }}</span>
                  <span class="theme-card-desc">{{ option.desc }}</span>
                </button>
              </div>
            </div>

            <div class="pref-block">
              <h3 class="pref-title">主题色</h3>
              <div class="color-row">
                <button
                  v-for="item in THEME_COLORS"
                  :key="item.color"
                  type="button"
                  class="color-dot"
                  :class="{ active: theme.primaryColor === item.color }"
                  :style="{ background: item.color }"
                  :title="item.name"
                  @click="theme.setPrimaryColor(item.color)"
                />
              </div>
            </div>

            <div class="pref-block">
              <h3 class="pref-title">布局选项</h3>
              <div class="pref-switches">
                <div class="pref-switch-row">
                  <div>
                    <div class="pref-switch-label">顶栏使用主题色</div>
                    <div class="pref-switch-desc">顶栏与 Logo 区域跟随主题色</div>
                  </div>
                  <NSwitch
                    :value="theme.headerUsePrimaryColor"
                    @update:value="theme.setHeaderUsePrimaryColor"
                  />
                </div>
                <div class="pref-switch-row">
                  <div>
                    <div class="pref-switch-label">显示多页签栏</div>
                    <div class="pref-switch-desc">内容区顶部保留已打开页面标签</div>
                  </div>
                  <NSwitch :value="theme.showTabs" @update:value="theme.setShowTabs" />
                </div>
              </div>
            </div>
          </template>
        </main>
      </div>
    </div>
  </PageShell>
</template>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 1080px;
}

.profile-hero {
  position: relative;
  overflow: hidden;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 1px 3px rgb(0 0 0 / 0.08);
}

.hero-cover {
  height: 120px;
  background:
    radial-gradient(ellipse 80% 120% at 10% 0%, color-mix(in srgb, var(--primary-color, #1677ff) 45%, transparent), transparent 55%),
    linear-gradient(135deg, #0f172a 0%, #1e293b 48%, #334155 100%);
}

.hero-body {
  display: flex;
  gap: 20px;
  align-items: flex-end;
  padding: 0 24px 22px;
  margin-top: -40px;
}

.hero-avatar-wrap {
  position: relative;
  flex-shrink: 0;
}

.hero-avatar {
  border: 4px solid #fff;
  box-shadow: 0 8px 24px rgb(15 23 42 / 0.18);
  font-size: 36px;
  font-weight: 700;
}

.avatar-upload {
  position: absolute;
  right: 2px;
  bottom: 2px;
}

.avatar-edit {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 2px solid #fff;
  border-radius: 999px;
  background: #0f172a;
  color: #fff;
  cursor: pointer;
  transition: transform 0.15s ease, background 0.15s ease;
}

.avatar-edit:hover:not(:disabled) {
  background: var(--primary-color, #1677ff);
  transform: scale(1.05);
}

.avatar-edit:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.hero-meta {
  flex: 1;
  min-width: 0;
  padding-bottom: 4px;
}

.hero-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.hero-name {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.3;
}

.hero-username {
  margin: 4px 0 10px;
  font-size: 13px;
  color: #64748b;
}

.hero-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 12px;
}

.profile-layout {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.profile-nav {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 10px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 1px 3px rgb(0 0 0 / 0.08);
}

.nav-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  width: 100%;
  padding: 12px 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s ease;
}

.nav-item:hover {
  background: #f8fafc;
}

.nav-item.active {
  background: color-mix(in srgb, var(--primary-color, #1677ff) 10%, #fff);
}

.nav-icon {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: #f1f5f9;
  color: #64748b;
  flex-shrink: 0;
}

.nav-item.active .nav-icon {
  background: var(--primary-color, #1677ff);
  color: #fff;
}

.nav-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.nav-label {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.nav-desc {
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.35;
}

.profile-panel {
  min-height: 420px;
  padding: 22px 24px 24px;
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 1px 3px rgb(0 0 0 / 0.08);
}

.panel-header {
  margin-bottom: 20px;
  padding-bottom: 14px;
  border-bottom: 1px solid #f1f5f9;
}

.panel-header h2 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}

.panel-header p {
  margin: 0;
  font-size: 13px;
  color: #64748b;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.avatar-field {
  display: flex;
  gap: 8px;
  width: 100%;
}

.panel-actions {
  margin-top: 4px;
}

.password-form {
  max-width: 420px;
}

.security-tip {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 18px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f8fafc;
  color: #475569;
  font-size: 13px;
  line-height: 1.5;
}

.pwd-field {
  width: 100%;
}

.pwd-strength {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
  width: 100%;
  font-size: 12px;
}

.pwd-bars {
  display: flex;
  gap: 4px;
  flex: 1;
}

.pwd-bars i {
  height: 4px;
  flex: 1;
  border-radius: 999px;
  background: #e2e8f0;
}

.pref-block + .pref-block {
  margin-top: 28px;
}

.pref-title {
  margin: 0 0 12px;
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.theme-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.theme-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 14px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #fff;
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.theme-card:hover {
  border-color: #cbd5e1;
}

.theme-card.active {
  border-color: var(--primary-color, #1677ff);
  box-shadow: 0 0 0 1px var(--primary-color, #1677ff);
}

.theme-card-icon {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  margin-bottom: 4px;
  border-radius: 8px;
  background: #f1f5f9;
  color: #475569;
}

.theme-card.active .theme-card-icon {
  background: color-mix(in srgb, var(--primary-color, #1677ff) 14%, #fff);
  color: var(--primary-color, #1677ff);
}

.theme-card-label {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.theme-card-desc {
  font-size: 12px;
  color: #94a3b8;
}

.color-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.color-dot {
  width: 28px;
  height: 28px;
  border: 2px solid transparent;
  border-radius: 8px;
  cursor: pointer;
  transition: transform 0.15s ease;
}

.color-dot:hover {
  transform: scale(1.08);
}

.color-dot.active {
  box-shadow: 0 0 0 2px #fff, 0 0 0 4px #0f172a;
}

.pref-switches {
  display: flex;
  flex-direction: column;
  gap: 4px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  overflow: hidden;
}

.pref-switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  background: #fff;
}

.pref-switch-row + .pref-switch-row {
  border-top: 1px solid #f1f5f9;
}

.pref-switch-label {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.pref-switch-desc {
  margin-top: 2px;
  font-size: 12px;
  color: #94a3b8;
}

body.dark-theme .profile-hero,
body.dark-theme .profile-nav,
body.dark-theme .profile-panel,
body.dark-theme .theme-card,
body.dark-theme .pref-switch-row {
  background: #18181c;
}

body.dark-theme .hero-avatar {
  border-color: #18181c;
}

body.dark-theme .hero-name,
body.dark-theme .nav-label,
body.dark-theme .panel-header h2,
body.dark-theme .pref-title,
body.dark-theme .theme-card-label,
body.dark-theme .pref-switch-label {
  color: #ffffffe6;
}

body.dark-theme .hero-username,
body.dark-theme .nav-desc,
body.dark-theme .panel-header p,
body.dark-theme .theme-card-desc,
body.dark-theme .pref-switch-desc {
  color: #ffffff73;
}

body.dark-theme .chip,
body.dark-theme .nav-icon,
body.dark-theme .theme-card-icon,
body.dark-theme .security-tip {
  background: #27272a;
  color: #ffffffa6;
}

body.dark-theme .nav-item:hover {
  background: #232326;
}

body.dark-theme .nav-item.active {
  background: color-mix(in srgb, var(--primary-color, #1677ff) 22%, #18181c);
}

body.dark-theme .panel-header {
  border-bottom-color: #2a2a2e;
}

body.dark-theme .theme-card,
body.dark-theme .pref-switches {
  border-color: #2a2a2e;
}

body.dark-theme .pref-switch-row + .pref-switch-row {
  border-top-color: #2a2a2e;
}

body.dark-theme .pwd-bars i {
  background: #3f3f46;
}

body.dark-theme .color-dot.active {
  box-shadow: 0 0 0 2px #18181c, 0 0 0 4px #fff;
}

@media (max-width: 900px) {
  .profile-layout {
    grid-template-columns: 1fr;
  }

  .profile-nav {
    flex-direction: row;
    overflow-x: auto;
  }

  .nav-item {
    min-width: 160px;
  }

  .form-grid,
  .theme-cards {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .hero-body {
    flex-direction: column;
    align-items: flex-start;
    padding: 0 16px 18px;
  }

  .profile-panel {
    padding: 18px 16px;
  }
}
</style>
