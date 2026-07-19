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
      <div class="brand-word"><span>S</span> Somirk Admin</div>
      <h1>企业后台管理<br><em>开箱即用。</em></h1>
      <p>对齐 mars-admin 能力模型：用户、角色、菜单、部门、字典、日志。</p>
    </section>
    <section class="login-panel surface-card">
      <div><span class="eyebrow">WELCOME</span><h2>登录系统</h2><p>演示账号 admin / Somirk@2026</p></div>
      <form @submit.prevent="submit">
        <label>用户名<input v-model="username" autocomplete="username" class="focus-ring" /></label>
        <label>密码<input v-model="password" type="password" autocomplete="current-password" class="focus-ring" /></label>
        <p v-if="error" class="error">{{ error }}</p>
        <button class="primary-button focus-ring" :disabled="loading">{{ loading ? '登录中…' : '登录' }}</button>
      </form>
    </section>
  </main>
</template>
