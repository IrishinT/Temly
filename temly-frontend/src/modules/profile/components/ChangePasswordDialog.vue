<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { getApiErrorData } from '@/common/api/errors'
import { useNotificationStore } from '@/common/stores/notification'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'
import PasswordMeterCompact from '@/modules/auth/components/PasswordMeterCompact.vue'
import PasswordInput from '@/common/components/PasswordInput.vue'
import UiKitPasswordField from '@/modules/ui-kit/components/UiKitPasswordField.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitDialogActions from '@/common/components/UiKitDialogActions.vue'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import type { AuthResponse, ChangePasswordRequest } from '@/modules/auth/types'

const props = defineProps<{
  modelValue: boolean
  changePassword?: () => void
  uiKitDemo?: boolean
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
// Одна настройка видимости на все три поля
const showPassword = ref(false)

const isLoading = ref(false)
const serverError = ref('')

// Флаги взаимодействия для красивой подсветки ошибок
const newPasswordTouched = ref(false)
const confirmPasswordTouched = ref(false)

const passwordStrength = usePasswordStrength(newPassword)

// Проверка на совпадение с текущим паролем на лету
const isSamePassword = computed(() => {
  return Boolean(
    currentPassword.value &&
    newPassword.value &&
    currentPassword.value === newPassword.value
  )
})

// Проверка совпадения подтверждения пароля
const isPasswordMatch = computed(() => {
  return !confirmPassword.value || newPassword.value === confirmPassword.value
})

// Общая валидность для активности кнопки
const isFormValid = computed(() => {
  return Boolean(
    currentPassword.value &&
    newPassword.value &&
    confirmPassword.value &&
    passwordStrength.isValidComplexity.value &&
    !isSamePassword.value &&
    newPassword.value === confirmPassword.value
  )
})

// Сбрасываем форму при каждом открытии
watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      currentPassword.value = ''
      newPassword.value = ''
      confirmPassword.value = ''
      showPassword.value = false
      serverError.value = ''
      newPasswordTouched.value = false
      confirmPasswordTouched.value = false
    }
  }
)

function close() {
  emit('update:modelValue', false)
}

async function handleSubmit() {
  serverError.value = ''
  newPasswordTouched.value = true
  confirmPasswordTouched.value = true

  if (!isFormValid.value || isLoading.value) return

  isLoading.value = true

  try {
    const payload: ChangePasswordRequest = {
      currentPassword: currentPassword.value,
      newPassword: newPassword.value
    }

    if (props.changePassword) props.changePassword()
    else {
      const res = await api.post<AuthResponse>('/users/me/password', payload)
      auth.setAccessToken(res.data.token)
    }
    notify.success(t('profile.passwordUpdated'))
    close()
  } catch (err: unknown) {
    const data = getApiErrorData<{ code?: string; message?: string }>(err)
    if (data?.code === 'PASSWORD_MISMATCH') {
      serverError.value = t('profile.passwordMismatch')
    } else if (data?.code === 'PASSWORD_SAME_AS_OLD') {
      serverError.value = t('profile.passwordSameAsOld')
    } else {
      serverError.value = data?.message || t('common.errors.server')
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
    <UiKitDialogFrame :ui-kit="props.uiKitDemo" variant="form" class="bg-surface rounded-xl border pa-2">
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
        <v-card-text :class="['px-5 pt-2 pb-3 d-flex flex-column', uiKitDemo ? 'ga-2' : 'ga-3']">
          <p class="text-caption text-medium-emphasis mb-1">
            {{ t('profile.changePasswordDesc') }}
          </p>

          <!-- Ошибка только от сервера (например, если текущий пароль не подошел) -->
          <div v-if="serverError" class="error-msg pa-2 rounded-lg text-caption">
            {{ serverError }}
          </div>

          <!-- 1. Текущий пароль -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('profile.currentPassword') }}
            </label>
            <UiKitFormControls v-if="uiKitDemo" fill="dark">
              <UiKitPasswordField v-model="currentPassword" v-model:visible="showPassword" required autofocus autocomplete="current-password" :aria-label="t('profile.currentPassword')" @update:model-value="serverError = ''" />
            </UiKitFormControls>
            <PasswordInput v-else v-model="currentPassword" v-model:visible="showPassword" required autofocus @input="serverError = ''" />
          </div>

          <!-- 2. Новый пароль -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('profile.newPasswordMin') }}
            </label>
            <UiKitFormControls v-if="uiKitDemo" fill="dark">
              <UiKitPasswordField v-model="newPassword" v-model:visible="showPassword" required minlength="8" autocomplete="new-password" :aria-label="t('profile.newPasswordMin')" :invalid="!!((newPasswordTouched || newPassword) && isSamePassword)" :error-messages="[t('profile.passwordSameAsOld')]" @blur="newPasswordTouched = true" @update:model-value="serverError = ''" />
            </UiKitFormControls>
            <PasswordInput v-else v-model="newPassword" v-model:visible="showPassword" required minlength="8" :invalid="!!((newPasswordTouched || newPassword) && isSamePassword)" @blur="newPasswordTouched = true" @input="serverError = ''" />

            <!-- Если совпадает с текущим — выводим ошибку -->
            <div v-if="isSamePassword && !uiKitDemo" class="field-error">
              {{ t('profile.passwordSameAsOld') }}
            </div>

            <!-- Шкалу надежности показываем только если пароль НЕ совпадает с текущим -->
            <PasswordMeterCompact
              v-if="!isSamePassword"
              :strength="passwordStrength.strength.value"
              :score="passwordStrength.diversityScore.value"
              :ui-kit-demo="uiKitDemo"
            />
          </div>

          <!-- 3. Повтор пароля -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('auth.confirmPassword') }}
            </label>
            <UiKitFormControls v-if="uiKitDemo" fill="dark">
              <UiKitPasswordField v-model="confirmPassword" v-model:visible="showPassword" required minlength="8" autocomplete="new-password" :aria-label="t('auth.confirmPassword')" :invalid="confirmPasswordTouched && !isPasswordMatch" :error-messages="[t('auth.passwordsMismatch')]" @blur="confirmPasswordTouched = true" @update:model-value="serverError = ''" />
            </UiKitFormControls>
            <PasswordInput v-else v-model="confirmPassword" v-model:visible="showPassword" required minlength="8" :invalid="confirmPasswordTouched && !isPasswordMatch" @blur="confirmPasswordTouched = true" @input="serverError = ''" />
            <div v-if="confirmPasswordTouched && !isPasswordMatch && !uiKitDemo" class="field-error">
              {{ t('auth.passwordsMismatch') }}
            </div>
          </div>
        </v-card-text>

        <UiKitDialogActions v-if="uiKitDemo" layout="form" class="px-5 pb-4 pt-2">
          <template #cancel><UiKitButton kind="outlined" intent="cancel" :disabled="isLoading" @click="close">{{ t('common.cancel') }}</UiKitButton></template>
          <UiKitButton kind="primary" intent="confirm" type="submit" :loading="isLoading" :disabled="!isFormValid">{{ t('profile.savePassword') }}</UiKitButton>
        </UiKitDialogActions>
        <v-card-actions v-else class="px-5 pb-4 pt-2 d-flex ga-3">
          <v-btn
            variant="tonal"
            size="large"
            class="text-none flex-1-1 rounded-lg font-weight-bold cancel-btn"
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
            class="text-none flex-1-1 rounded-lg font-weight-bold"
            :loading="isLoading"
            :disabled="!isFormValid"
          >
            {{ t('profile.savePassword') }}
          </v-btn>
        </v-card-actions>
      </form>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.text-h {
  color: var(--ui-kit-text-primary);
}

.field-error {
  color: #ef4444;
  font-size: 0.75rem;
  margin-top: 0.35rem;
  font-weight: 500;
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
}

.error-msg {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
}
</style>
