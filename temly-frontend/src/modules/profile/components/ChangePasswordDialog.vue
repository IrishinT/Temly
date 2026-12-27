<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { getApiErrorData } from '@/common/api/errors'
import { useNotificationStore } from '@/common/stores/notification'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'
import PasswordMeterCompact from '@/modules/auth/components/PasswordMeterCompact.vue'
import PasswordField from '@/common/components/PasswordField.vue'
import FormControls from '@/common/components/FormControls.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import type { AuthResponse, ChangePasswordRequest } from '@/modules/auth/types'

const props = defineProps<{
  modelValue: boolean
  changePassword?: () => void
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
    <DialogFrame variant="form" class="bg-surface rounded-xl border pa-2">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold d-flex align-center justify-space-between">
        <div class="d-flex align-center ga-2 text-h">
          <v-icon icon="mdi-shield-lock-outline" size="24" color="primary" />
          {{ t('profile.changePassword') }}
        </div>
        <v-tooltip :text="t('common.close')"><template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-close" variant="text" size="small" density="comfortable" :aria-label="t('common.close')" :disabled="isLoading" @click="close" /></template></v-tooltip>
      </v-card-title>

      <form @submit.prevent="handleSubmit">
        <v-card-text class="px-5 pt-2 pb-3 d-flex flex-column ga-2">
          <p class="text-caption text-medium-emphasis mb-1">
            {{ t('profile.changePasswordDesc') }}
          </p>

          <!-- Ошибка только от сервера (например, если текущий пароль не подошел) -->
          <v-alert v-if="serverError" type="error" variant="tonal" class="mb-0">{{ serverError }}</v-alert>

          <FormControls fill="dark">
            <div class="d-flex flex-column ga-2">
              <div>
                <label for="change-current-password" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('profile.currentPassword') }}</label>
                <PasswordField id="change-current-password" v-model="currentPassword" v-model:visible="showPassword" :aria-label="t('profile.currentPassword')" required autofocus @update:model-value="serverError = ''" />
              </div>
              <div>
                <label for="change-new-password" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('profile.newPasswordMin') }}</label>
                <PasswordField
                  id="change-new-password"
                  v-model="newPassword"
                  v-model:visible="showPassword"
                  :aria-label="t('profile.newPasswordMin')"
                  required
                  minlength="8"
                  :invalid="!!((newPasswordTouched || newPassword) && isSamePassword)"
                  :error-messages="[t('profile.passwordSameAsOld')]"
                  @blur="newPasswordTouched = true"
                  @update:model-value="serverError = ''"
                />
                <PasswordMeterCompact v-if="!isSamePassword" :strength="passwordStrength.strength.value" :score="passwordStrength.diversityScore.value" />
              </div>
              <div>
                <label for="change-confirm-password" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.confirmPassword') }}</label>
                <PasswordField
                  id="change-confirm-password"
                  v-model="confirmPassword"
                  v-model:visible="showPassword"
                  :aria-label="t('auth.confirmPassword')"
                  required
                  minlength="8"
                  :invalid="confirmPasswordTouched && !isPasswordMatch"
                  :error-messages="[t('auth.passwordsMismatch')]"
                  @blur="confirmPasswordTouched = true"
                  @update:model-value="serverError = ''"
                />
              </div>
            </div>
          </FormControls>
        </v-card-text>

        <DialogActions layout="form" class="px-5 pb-4 pt-2">
          <template #cancel><BaseButton kind="outlined" intent="cancel" :disabled="isLoading" @click="close">{{ t('common.cancel') }}</BaseButton></template>
          <BaseButton kind="primary" intent="confirm" type="submit" :loading="isLoading" :disabled="!isFormValid">{{ t('profile.savePassword') }}</BaseButton>
        </DialogActions>
      </form>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.text-h {
  color: var(--text-primary);
}
</style>
