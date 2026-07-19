<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '@/api/client'
import { resetNavigationRoutes } from '@/router'
import { useNavigationStore } from '@/stores/navigation'
import { usePermissionStore } from '@/stores/permission'

const router = useRouter()
const navigation = useNavigationStore()
const permission = usePermissionStore()
const username = ref('admin')
const password = ref('Somirk@2026')
const loading = ref(false)
const error = ref('')
async function submit() {
  loading.value = true; error.value = ''
  try {
    await login(username.value, password.value)
    navigation.reset()
    permission.reset()
    resetNavigationRoutes()
    await router.replace('/')
  }
  catch (cause) { error.value = cause instanceof Error ? cause.message : '登录失败' }
  finally { loading.value = false }
}
</script>

<template>
  <main class="login-page">
    <section class="login-copy">
      <div class="brand-word"><span>S</span> Somirk Platform</div>
      <h1>让企业应用开发<br><em>更简单，也更优雅。</em></h1>
      <p>模块化、AI Native、跨端一致的下一代企业应用开发平台。</p>
      <div class="ambient-card"><span class="ambient-dot" /> Platform status <strong>All systems operational</strong></div>
    </section>
    <section class="login-panel surface-card">
      <div><span class="eyebrow">WELCOME BACK</span><h2>登录工作空间</h2><p>使用你的 Somirk Platform 账户继续</p></div>
      <form @submit.prevent="submit">
        <label>用户名<input v-model="username" autocomplete="username" class="focus-ring" /></label>
        <label>密码<input v-model="password" type="password" autocomplete="current-password" class="focus-ring" /></label>
        <p v-if="error" class="error">{{ error }}</p>
        <button class="primary-button focus-ring" :disabled="loading">{{ loading ? '正在登录…' : '进入平台' }}</button>
      </form>
      <small>演示账号已预填，仅用于本地开发环境。</small>
    </section>
  </main>
</template>
