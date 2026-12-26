<script setup lang="ts">
import { getApiErrorData, getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useCooldown } from './composables/useCooldown'
import type { ForgotPasswordRequest, ForgotPasswordResponse } from './types'

// Запасной интервал, если сервер не вернул retryAfterSeconds (например, 429 от nginx)
const FALLBACK_COOLDOWN_SECONDS = 60

const { t } = useI18n()

const email = ref('')
const isLoading = ref(false)
const isSubmitted = ref(false)
const error = ref('')
const { cooldown, startCooldown } = useCooldown()

// Сервер отвечает 200 и во время кулдауна, письмо при этом не уходит: показываем таймер
async function handleSubmit() {
  if (!email.value.trim() || cooldown.value > 0) return
  isLoading.value = true
  error.value = ''
  try {
    const payload: ForgotPasswordRequest = { email: email.value.trim() }
    const res = await api.post<ForgotPasswordResponse>('/auth/forgot-password', payload)
    isSubmitted.value = true
    startCooldown(res.data?.retryAfterSeconds || FALLBACK_COOLDOWN_SECONDS)
  } catch (err: unknown) {
    if (getApiErrorStatus(err) === 429) {
      const data = getApiErrorData<{ retryAfterSeconds?: number }>(err)
      startCooldown(data?.retryAfterSeconds || FALLBACK_COOLDOWN_SECONDS)
    } else {
      error.value = getApiErrorMessage(err) || t('common.errors.server')
    }
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <div class="auth-wrapper">
    <div class="auth-card">
      <div v-if="isSubmitted" class="text-center py-2">
        <div class="icon-circle mb-4">
          <v-icon icon="mdi-email-fast-outline" size="40" color="primary" />
        </div>
        <h2 class="text-h6 font-weight-bold mb-2">{{ t('auth.resetLinkSentTitle') }}</h2>
        <p class="text-body-2 text-medium-emphasis mb-6">
          {{ t('auth.resetLinkSent') }}
        </p>
        <v-btn
          block
          variant="tonal"
          color="primary"
          class="text-none font-weight-bold mb-3"
          :loading="isLoading"
          :disabled="cooldown > 0"
          @click="handleSubmit"
        >
          <span v-if="cooldown > 0">{{ t('auth.resendWait', { n: cooldown }) }}</span>
          <span v-else>{{ t('auth.resetLinkResendBtn') }}</span>
        </v-btn>
        <RouterLink to="/login" class="btn-link">
          {{ t('auth.backToLogin') }}
        </RouterLink>
      </div>

      <div v-else>
        <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.forgotPasswordTitle') }}</h2>
        <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.forgotPasswordDesc') }}</p>

        <form @submit.prevent="handleSubmit" class="form">
          <div v-if="error" class="error-msg pa-2 rounded mb-2">{{ error }}</div>

          <div>
            <label class="text-caption text-medium-emphasis">{{ t('auth.email') }}</label>
            <input v-model="email" type="email" required placeholder="ivan@example.com" />
          </div>

          <v-btn
            type="submit"
            color="primary"
            block
            class="text-none font-weight-bold mt-2"
            :loading="isLoading"
            :disabled="cooldown > 0"
          >
            <span v-if="cooldown > 0">{{ t('auth.resendWait', { n: cooldown }) }}</span>
            <span v-else>{{ t('auth.sendResetLink') }}</span>
          </v-btn>

          <p class="switch-link mt-4 mb-0">
            <RouterLink to="/login" class="text-medium-emphasis">
              {{ t('auth.backToLogin') }}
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
  max-width: 400px;
  padding: 2.25rem;
  background: var(--ui-kit-surface);
  border: 1px solid var(--ui-kit-border);
  border-radius: 16px;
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
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
}

input:focus {
  border-color: var(--ui-kit-primary);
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

.switch-link, .btn-link {
  text-align: center;
  font-size: 0.9rem;
  text-decoration: none;
}
</style>
