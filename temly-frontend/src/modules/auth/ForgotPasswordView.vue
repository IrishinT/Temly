<script setup lang="ts">
import { getApiErrorData, getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useCooldown } from './composables/useCooldown'
import type { ForgotPasswordRequest, ForgotPasswordResponse } from './types'
import FormControls from '@/common/components/FormControls.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import AuthStatusIcon from '@/common/components/AuthStatusIcon.vue'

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
        <AuthStatusIcon tone="info" icon="mdi-email-fast-outline" />
        <h2 class="text-h6 font-weight-bold mb-2">{{ t('auth.resetLinkSentTitle') }}</h2>
        <p class="text-body-2 text-medium-emphasis mb-6">
          {{ t('auth.resetLinkSent') }}
        </p>
        <BaseButton
          kind="primary"
          block
          :loading="isLoading"
          :disabled="cooldown > 0"
          @click="handleSubmit"
        >
          <span v-if="cooldown > 0">{{ t('auth.resendWait', { n: cooldown }) }}</span>
          <span v-else>{{ t('auth.resetLinkResendBtn') }}</span>
        </BaseButton>
        <BaseButton kind="ghost" block class="mt-3" to="/login">{{ t('auth.backToLogin') }}</BaseButton>
      </div>

      <div v-else>
        <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.forgotPasswordTitle') }}</h2>
        <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.forgotPasswordDesc') }}</p>

        <form @submit.prevent="handleSubmit" class="form">
          <v-alert v-if="error" type="error" variant="tonal" class="mb-2">{{ error }}</v-alert>

          <FormControls fill="light">
            <label for="forgot-email" class="d-block text-caption text-medium-emphasis mb-1">{{ t('auth.email') }}</label>
            <v-text-field id="forgot-email" v-model="email" type="email" required placeholder="ivan@example.com" hide-details />
          </FormControls>

          <BaseButton
            kind="primary"
            type="submit"
            block
            :loading="isLoading"
            :disabled="cooldown > 0"
          >
            <span v-if="cooldown > 0">{{ t('auth.resendWait', { n: cooldown }) }}</span>
            <span v-else>{{ t('auth.sendResetLink') }}</span>
          </BaseButton>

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
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.switch-link {
  text-align: center;
  font-size: 0.9rem;
  text-decoration: none;
}
</style>
