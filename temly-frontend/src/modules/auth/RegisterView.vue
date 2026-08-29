<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, RouterLink } from 'vue-router'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import type { AuthResponse } from '@/modules/auth/types'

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
    error.value = err.response?.data?.message || 'Ошибка регистрации'
  }
}
</script>

<template>
  <div class="auth-card">
    <h2>Регистрация</h2>
    <form @submit.prevent="handleRegister" class="form">
      <div v-if="error" class="error-msg">{{ error }}</div>
      
      <label>Email</label>
      <input v-model="email" type="email" required placeholder="user@example.com" />

      <label>Пароль (от 6 символов)</label>
      <input v-model="password" type="password" required minlength="6" />

      <button type="submit" class="btn-primary">Зарегистрироваться</button>
      
      <p class="switch-link">
        Уже есть аккаунт? <RouterLink to="/login">Войти</RouterLink>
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