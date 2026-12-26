<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import type { ResetPasswordRequest } from '@/modules/auth/types'
import { usePasswordStrength } from './composables/usePasswordStrength'
import PasswordMeterCompact from './components/PasswordMeterCompact.vue'
import PasswordInput from '@/common/components/PasswordInput.vue'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const notify = useNotificationStore()

const newPassword = ref('')
const confirmPassword = ref('')
// Одна настройка видимости на форму: глаз в любом поле показывает оба
const showPassword = ref(false)
const isLoading = ref(false)
const error = ref('')

const passwordStrength = usePasswordStrength(newPassword)

async function handleReset() {
  const token = route.query.token as string
  if (!token) {
    error.value = t('auth.invalidResetToken')
    return
  }

  if (passwordStrength.lengthIssue.value) {
    error.value = passwordStrength.lengthIssue.value === 'short'
      ? t('auth.passwordTooShort')
      : t('auth.passwordTooLong')
    return
  }

  if (!passwordStrength.isValidComplexity.value) {
    error.value = t('auth.passwordTooWeak')
    return
  }

  if (newPassword.value !== confirmPassword.value) {
    error.value = t('auth.passwordsMismatch')
    return
  }

  isLoading.value = true
  error.value = ''

  try {
    const payload: ResetPasswordRequest = {
      token,
      newPassword: newPassword.value
    }
    await api.post('/auth/reset-password', payload)
    notify.success(t('auth.passwordChangedSuccess'))
    router.push('/login')
  } catch (err: unknown) {
    error.value = getApiErrorMessage(err) || t('common.errors.server')
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <div class="auth-wrapper">
    <div class="auth-card">
      <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.resetPasswordTitle') }}</h2>
      <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.resetPasswordDesc') }}</p>

      <form @submit.prevent="handleReset" class="form">
        <div v-if="error" class="error-msg pa-2 rounded mb-2">{{ error }}</div>

        <div>
          <label class="text-caption text-medium-emphasis">{{ t('auth.newPassword') }}</label>
          <PasswordInput
            v-model="newPassword"
            v-model:visible="showPassword"
            required
            minlength="8"
          />
          <PasswordMeterCompact
            :strength="passwordStrength.strength.value"
            :score="passwordStrength.diversityScore.value"
          />
        </div>

        <div>
          <label class="text-caption text-medium-emphasis">{{ t('auth.confirmPassword') }}</label>
          <PasswordInput
            v-model="confirmPassword"
            v-model:visible="showPassword"
            required
            minlength="8"
          />
        </div>

        <v-btn
          type="submit"
          color="primary"
          block
          class="text-none font-weight-bold mt-2"
          :loading="isLoading"
          :disabled="!passwordStrength.isValidComplexity.value || newPassword !== confirmPassword"
        >
          {{ t('common.save') }}
        </v-btn>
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

.error-msg {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
  font-size: 0.85rem;
}
</style>
