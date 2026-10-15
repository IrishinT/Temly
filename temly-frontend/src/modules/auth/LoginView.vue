<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, useRoute, RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useNotificationStore } from '@/common/stores/notification'
import type { AuthResponse } from '@/modules/auth/types'

const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const notify = useNotificationStore()

const email = ref('')
const password = ref('')
const isLoading = ref(false)
const error = ref('')

const isNotVerified = ref(false)
const isResending = ref(false)
const resendCooldown = ref(0)
let timerInterval: any = null

function startCooldown(seconds: number) {
  resendCooldown.value = seconds
  clearInterval(timerInterval)
  timerInterval = setInterval(() => {
    resendCooldown.value -= 1
    if (resendCooldown.value <= 0) {
      clearInterval(timerInterval)
    }
  }, 1000)
}

async function handleLogin() {
  error.value = ''
  isNotVerified.value = false
  isLoading.value = true

  try {
    const res = await api.post<AuthResponse>('/auth/login', {
      email: email.value.trim(),
      password: password.value
    })
    auth.saveAuth(res.data)
    await auth.fetchUser()

    const redirectPath = (route.query.redirect as string) || '/'
    router.push(redirectPath)
  } catch (err: any) {
    const data = err.response?.data
    if (err.response?.status === 403 && data?.code === 'USER_NOT_VERIFIED') {
      isNotVerified.value = true
      error.value = data.message || t('auth.notVerifiedDesc')
    } else {
      error.value = data?.message || t('auth.loginError')
    }
  } finally {
    isLoading.value = false
  }
}

async function handleResendVerification() {
  if (resendCooldown.value > 0 || isResending.value) return
  isResending.value = true
  try {
    await api.post('/auth/resend-verification', { email: email.value.trim() })
    notify.success(t('auth.resendSuccess'))
    startCooldown(60)
  } catch (err: any) {
    if (err.response?.status === 429) {
      startCooldown(err.response.data?.retryAfterSeconds || 60)
    } else {
      notify.error(err.response?.data?.message || t('auth.resendError'))
    }
  } finally {
    isResending.value = false
  }
}
</script>

<template>
  <div class="auth-wrapper">
    <div class="auth-card">
      <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.loginTitle') }}</h2>
      <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.loginSubtitle') }}</p>

      <form @submit.prevent="handleLogin" class="form">
        <!-- Блок ошибки при неподтвержденной почте -->
        <div v-if="isNotVerified" class="unverified-box pa-3 rounded-lg mb-2">
          <div class="d-flex align-center ga-2 mb-2 text-warning font-weight-medium text-caption">
            <v-icon icon="mdi-alert-circle-outline" size="18" />
            {{ t('auth.notVerifiedTitle') }}
          </div>
          <p class="text-caption text-medium-emphasis mb-2">
            {{ error }}
          </p>
          <v-btn
            size="small"
            variant="tonal"
            color="warning"
            block
            class="text-none font-weight-bold"
            :loading="isResending"
            :disabled="resendCooldown > 0"
            @click="handleResendVerification"
          >
            <span v-if="resendCooldown > 0">
              {{ t('auth.resendWait', { n: resendCooldown }) }}
            </span>
            <span v-else>
              {{ t('auth.resendBtn') }}
            </span>
          </v-btn>
        </div>

        <div v-else-if="error" class="error-msg pa-2 rounded mb-2">
          {{ error }}
        </div>

        <div>
          <label class="text-caption text-medium-emphasis">{{ t('auth.email') }}</label>
          <input v-model="email" type="email" required placeholder="ivan@example.com" />
        </div>

        <div>
          <label class="text-caption text-medium-emphasis">{{ t('auth.password') }}</label>
          <input v-model="password" type="password" required />
          <div class="forgot-row">
            <RouterLink to="/forgot-password" class="forgot-link text-caption text-primary">
              {{ t('auth.forgotPassword') }}
            </RouterLink>
          </div>
        </div>

        <v-btn
          type="submit"
          color="primary"
          block
          class="text-none font-weight-bold mt-2"
          :loading="isLoading"
        >
          {{ t('auth.loginBtn') }}
        </v-btn>

        <p class="switch-link mt-4 mb-0">
          {{ t('auth.noAccount') }}
          <RouterLink to="/register" class="text-primary font-weight-medium">
            {{ t('auth.toRegister') }}
          </RouterLink>
        </p>
      </form>
    </div>
  </div>
</template>

<style scoped>
.auth-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: calc(100vh - 4rem);
}

.auth-card {
  width: 100%;
  max-width: 400px;
  padding: 2.25rem;
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.25);
}

.form {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

input {
  width: 100%;
  padding: 0.65rem 0.8rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}

input:focus {
  border-color: var(--accent);
}

.error-msg {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
  font-size: 0.85rem;
}

.unverified-box {
  background: rgba(245, 158, 11, 0.1);
  border: 1px solid rgba(245, 158, 11, 0.3);
}

.switch-link {
  text-align: center;
  font-size: 0.9rem;
}

.forgot-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 0.4rem;
}

.forgot-link {
  text-decoration: none;
}

.forgot-link:hover {
  text-decoration: underline;
}

.text-primary {
  color: var(--accent);
  text-decoration: none;
}

.text-primary:hover {
  text-decoration: underline;
}
</style>