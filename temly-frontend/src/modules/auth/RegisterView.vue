<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import type { AuthResponse } from '@/modules/auth/types'

const { t } = useI18n()
const router = useRouter()
const auth = useAuthStore()

const email = ref('')
const password = ref('')
const error = ref('')

async function handleRegister() {
  error.value = ''
  try {
    const res = await api.post<AuthResponse>('/auth/register', {
      email: email.value,
      password: password.value
    })
    auth.saveAuth(res.data)
    router.push('/')
  } catch (err: any) {
    error.value = err.response?.data?.message || t('auth.registerError')
  }
}
</script>

<template>
  <div class="auth-card">
    <h2>{{ t('auth.registerTitle') }}</h2>
    <form @submit.prevent="handleRegister" class="form">
      <div v-if="error" class="error-msg">{{ error }}</div>
      
      <label>{{ t('auth.email') }}</label>
      <input v-model="email" type="email" required placeholder="user@example.com" />

      <label>{{ t('auth.passwordMin') }}</label>
      <input v-model="password" type="password" required minlength="6" />

      <button type="submit" class="btn-primary">{{ t('auth.registerBtn') }}</button>
      
      <p class="switch-link">
        {{ t('auth.hasAccount') }} <RouterLink to="/login">{{ t('auth.toLogin') }}</RouterLink>
      </p>
    </form>
  </div>
</template>

<style scoped>
.auth-card {
  max-width: 380px;
  margin: 4rem auto;
  padding: 2rem;
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
}
.form {
  display: flex;
  flex-direction: column;
  gap: 0.8rem;
  margin-top: 1rem;
}
input {
  padding: 0.6rem;
  border-radius: 4px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
}
.btn-primary {
  margin-top: 0.5rem;
  padding: 0.7rem;
  background: var(--accent);
  color: white;
  border: none;
  border-radius: 4px;
  font-weight: bold;
  cursor: pointer;
}
.error-msg {
  color: #ff4d4f;
  font-size: 0.9rem;
}
.switch-link {
  text-align: center;
  font-size: 0.9rem;
  margin-top: 1rem;
}
</style>