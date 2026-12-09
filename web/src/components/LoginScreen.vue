<script setup>
import { ref } from 'vue'
import { login } from '@/store'

defineProps({ message: { type: String, default: '' } })

const username = ref('')
const password = ref('')
const busy = ref(false)
const localMessage = ref('')

async function submit() {
  if (busy.value) return
  busy.value = true
  localMessage.value = '正在登录…'
  try {
    await login(username.value.trim(), password.value)
    password.value = ''
    localMessage.value = ''
  } catch (error) {
    localMessage.value = error.status === 401 ? '账号或密码错误' : '登录失败，请稍后重试'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <main class="login-screen">
    <form class="card login-card" @submit.prevent="submit">
      <div class="brand-logo">
        <div class="logo-mark" aria-hidden="true"><span /><span /><span /></div>
        <div><strong>透镜 <em>GEO</em></strong><small>生成式引擎优化平台</small></div>
      </div>
      <h1>登录工作台</h1>
      <label class="form-label" for="login-username">账号</label>
      <input id="login-username" v-model="username" class="input" name="username"
             autocomplete="username" maxlength="80" required>
      <label class="form-label" for="login-password">密码</label>
      <input id="login-password" v-model="password" class="input" type="password" name="password"
             autocomplete="current-password" required>
      <p class="form-help" role="status" aria-live="polite">{{ localMessage || message }}</p>
      <button type="submit" class="button primary" :disabled="busy">登录</button>
    </form>
  </main>
</template>
