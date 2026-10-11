<script setup lang="ts">
import { ref, onUnmounted } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import type { RegisterRequest } from '@/modules/auth/types'

const { t } = useI18n()
const notify = useNotificationStore()

const firstName = ref('')
const lastName = ref('')
const email = ref('')
const password = ref('')

const isLoading = ref(false)
const isSubmitted = ref(false)
const error = ref('')

// Логика повторной отправки письма и таймера (429)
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

onUnmounted(() => {
  clearInterval(timerInterval)
})

async function handleRegister() {
  error.value = ''
  isLoading.value = true
  try {
    const payload: RegisterRequest = {
      firstName: firstName.value.trim(),
      lastName: lastName.value.trim(),
      email: email.value.trim(),
      password: password.value
    }
    await api.post('/auth/register', payload)
    isSubmitted.value = true
  } catch (err: any) {
    error.value = err.response?.data?.message || t('auth.registerError')
  } finally {
    isLoading.value = false
  }
}

async function handleResendEmail() {
  if (resendCooldown.value > 0 || isResending.value) return
  isResending.value = true
  try {
    await api.post('/auth/resend-verification', { email: email.value.trim() })
    notify.success(t('auth.resendSuccess'))
    startCooldown(60)
  } catch (err: any) {
    if (err.response?.status === 429) {
      const wait = err.response.data?.retryAfterSeconds || 60
      startCooldown(wait)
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
      <!-- Экран ожидания подтверждения почты -->
      <div v-if="isSubmitted" class="verification-pending-content text-center">
        <div class="icon-circle mb-4">
          <v-icon icon="mdi-email-check-outline" size="40" color="primary" />
        </div>

        <h2 class="text-h5 font-weight-bold mb-2">{{ t('auth.verifyEmailTitle') }}</h2>
        <p class="text-medium-emphasis text-body-2 mb-4">
          {{ t('auth.verifyEmailDesc') }}<br />
          <strong class="text-high-emphasis">{{ email }}</strong>
        </p>
        <p class="text-caption text-medium-emphasis mb-6">
          {{ t('auth.checkInbox') }}
        </p>

        <v-btn
          block
          variant="tonal"
          color="primary"
          class="text-none font-weight-bold mb-3"
          :loading="isResending"
          :disabled="resendCooldown > 0"
          @click="handleResendEmail"
        >
          <span v-if="resendCooldown > 0">
            {{ t('auth.resendWait', { n: resendCooldown }) }}
          </span>
          <span v-else>
            {{ t('auth.resendBtn') }}
          </span>
        </v-btn>

        <RouterLink to="/login" class="back-link">
          {{ t('auth.backToLogin') }}
        </RouterLink>
      </div>

      <!-- Форма регистрации -->
      <div v-else>
        <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.registerTitle') }}</h2>
        <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.registerSubtitle') }}</p>

        <form @submit.prevent="handleRegister" class="form">
          <div v-if="error" class="error-msg pa-2 rounded mb-2">
            {{ error }}
          </div>

          <div class="d-flex ga-2">
            <div class="flex-1-1">
              <label class="text-caption text-medium-emphasis">{{ t('auth.firstName') }}</label>
              <input v-model="firstName" type="text" required placeholder="Иван" />
            </div>
            <div class="flex-1-1">
              <label class="text-caption text-medium-emphasis">{{ t('auth.lastName') }}</label>
              <input v-model="lastName" type="text" required placeholder="Иванов" />
            </div>
          </div>

          <div>
            <label class="text-caption text-medium-emphasis">{{ t('auth.email') }}</label>
            <input v-model="email" type="email" required placeholder="ivan@example.com" />
          </div>

          <div>
            <label class="text-caption text-medium-emphasis">{{ t('auth.passwordMin') }}</label>
            <input v-model="password" type="password" required minlength="6" />
          </div>

          <v-btn
            type="submit"
            color="primary"
            block
            class="text-none font-weight-bold mt-2"
            :loading="isLoading"
          >
            {{ t('auth.registerBtn') }}
          </v-btn>

          <p class="switch-link mt-4 mb-0">
            {{ t('auth.hasAccount') }}
            <RouterLink to="/login" class="text-primary font-weight-medium">
              {{ t('auth.toLogin') }}
            </RouterLink>
          </p>
        </form>
      </div>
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
  max-width: 420px;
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

.icon-circle {
  width: 72px;
  height: 72px;
  margin: 0 auto;
  border-radius: 50%;
  background: rgba(170, 59, 255, 0.12);
  display: flex;
  align-items: center;
  justify-content: center;
}

.error-msg {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
  font-size: 0.85rem;
}

.switch-link, .back-link {
  text-align: center;
  font-size: 0.9rem;
}

.text-primary {
  color: var(--accent);
  text-decoration: none;
}

.text-primary:hover {
  text-decoration: underline;
}

.back-link {
  display: inline-block;
  color: var(--text);
  text-decoration: none;
}

.back-link:hover {
  color: var(--text-h);
}
</style>