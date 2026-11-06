<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'
import PasswordMeterCompact from '@/modules/auth/components/PasswordMeterCompact.vue'
import type { AuthResponse, ChangePasswordRequest } from '@/modules/auth/types'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const { t } = useI18n()
const notify = useNotificationStore()
const auth = useAuthStore()

const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')

const isLoading = ref(false)
const errorMessage = ref('')

const passwordStrength = usePasswordStrength(newPassword)

// Сбрасываем форму при каждом открытии
watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      currentPassword.value = ''
      newPassword.value = ''
      confirmPassword.value = ''
      errorMessage.value = ''
    }
  }
)

function close() {
  emit('update:modelValue', false)
}

async function handleSubmit() {
  errorMessage.value = ''

  if (passwordStrength.lengthIssue.value) {
    errorMessage.value = passwordStrength.lengthIssue.value === 'short'
      ? t('auth.passwordTooShort')
      : t('auth.passwordTooLong')
    return
  }

  if (!passwordStrength.isValidComplexity.value) {
    errorMessage.value = t('auth.passwordTooWeak')
    return
  }

  if (newPassword.value !== confirmPassword.value) {
    errorMessage.value = t('auth.passwordsMismatch')
    return
  }

  isLoading.value = true

  try {
    const payload: ChangePasswordRequest = {
      currentPassword: currentPassword.value,
      newPassword: newPassword.value
    }

    const res = await api.post<AuthResponse>('/users/me/password', payload)
    auth.setAccessToken(res.data.token)
    notify.success(t('profile.passwordUpdated'))
    close()
  } catch (err: any) {
    const data = err.response?.data
    if (data?.code === 'PASSWORD_MISMATCH') {
      errorMessage.value = t('profile.passwordMismatch')
    } else {
      errorMessage.value = data?.message || t('common.errors.server')
    }
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <v-dialog
    :model-value="modelValue"
    max-width="440"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <v-card class="bg-surface rounded-xl border pa-2">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold d-flex align-center justify-space-between">
        <div class="d-flex align-center ga-2 text-h">
          <v-icon icon="mdi-shield-lock-outline" size="24" color="primary" />
          {{ t('profile.changePassword') }}
        </div>
        <v-btn
          icon="mdi-close"
          variant="text"
          size="small"
          density="comfortable"
          :disabled="isLoading"
          @click="close"
        />
      </v-card-title>

      <form @submit.prevent="handleSubmit">
        <v-card-text class="px-5 pt-2 pb-3 d-flex flex-column ga-3">
          <p class="text-caption text-medium-emphasis mb-1">
            {{ t('profile.changePasswordDesc') }}
          </p>

          <div v-if="errorMessage" class="error-msg pa-2 rounded-lg text-caption">
            {{ errorMessage }}
          </div>

          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('profile.currentPassword') }}
            </label>
            <input
              v-model="currentPassword"
              type="password"
              required
              class="custom-input"
              autofocus
            />
          </div>

          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('profile.newPasswordMin') }}
            </label>
            <input
              v-model="newPassword"
              type="password"
              required
              minlength="8"
              class="custom-input"
            />
            <PasswordMeterCompact
              :strength="passwordStrength.strength.value"
              :score="passwordStrength.diversityScore.value"
            />
          </div>

          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('auth.confirmPassword') }}
            </label>
            <input
              v-model="confirmPassword"
              type="password"
              required
              minlength="8"
              class="custom-input"
            />
          </div>
        </v-card-text>

        <v-card-actions class="px-5 pb-4 pt-2 d-flex ga-3">
          <v-btn
            variant="tonal"
            size="large"
            class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
            :disabled="isLoading"
            @click="close"
          >
            {{ t('common.cancel') }}
          </v-btn>

          <v-btn
            color="primary"
            variant="flat"
            size="large"
            type="submit"
            class="text-none font-weight-bold flex-1-1 rounded-lg"
            :loading="isLoading"
            :disabled="!currentPassword || !passwordStrength.isValidComplexity.value || newPassword !== confirmPassword"
          >
            {{ t('profile.savePassword') }}
          </v-btn>
        </v-card-actions>
      </form>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}

.text-h {
  color: var(--text-h);
}

.custom-input {
  width: 100%;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--accent);
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--text-h) !important;
}

.error-msg {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
}
</style>