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
import PasswordField from '@/common/components/PasswordField.vue'
import FormControls from '@/common/components/FormControls.vue'
import BaseButton from '@/common/components/BaseButton.vue'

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
        <v-alert v-if="error" type="error" variant="tonal" class="mb-2">{{ error }}</v-alert>

        <FormControls fill="light">
          <div class="d-flex flex-column ga-3">
            <div>
              <label for="reset-new-password" class="d-block text-caption text-medium-emphasis mb-1">{{ t('auth.newPassword') }}</label>
              <PasswordField id="reset-new-password" v-model="newPassword" v-model:visible="showPassword" :aria-label="t('auth.newPassword')" required minlength="8" />
              <PasswordMeterCompact :strength="passwordStrength.strength.value" :score="passwordStrength.diversityScore.value" />
            </div>

            <div>
              <label for="reset-confirm-password" class="d-block text-caption text-medium-emphasis mb-1">{{ t('auth.confirmPassword') }}</label>
              <PasswordField id="reset-confirm-password" v-model="confirmPassword" v-model:visible="showPassword" :aria-label="t('auth.confirmPassword')" required minlength="8" />
            </div>
          </div>
        </FormControls>

        <BaseButton
          kind="primary"
          type="submit"
          block
          :loading="isLoading"
          :disabled="!passwordStrength.isValidComplexity.value || newPassword !== confirmPassword"
        >
          {{ t('common.save') }}
        </BaseButton>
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
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

</style>
