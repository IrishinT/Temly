<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, computed } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { normalizePersonName } from '@/common/utils/validation'
import type { RegisterRequest } from '@/modules/auth/types'
import { useRegistrationProgress } from './composables/useRegistrationProgress'
import { useInstanceConfig } from './composables/useInstanceConfig'
import RegisterProgressPanel from './components/RegisterProgressPanel.vue'
import VerifyEmailPending from './components/VerifyEmailPending.vue'
import PasswordField from '@/common/components/PasswordField.vue'
import FormControls from '@/common/components/FormControls.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import AuthStatusIcon from '@/common/components/AuthStatusIcon.vue'

const { t } = useI18n()
const router = useRouter()

const firstName = ref('')
const lastName = ref('')
const email = ref('')
const password = ref('')
const confirmPassword = ref('')

const showPassword = ref(false)

// Флаги "потроганности" полей для инлайн-валидации
const firstNameTouched = ref(false)
const lastNameTouched = ref(false)
const emailTouched = ref(false)
const passwordTouched = ref(false)
const confirmPasswordTouched = ref(false)

const isLoading = ref(false)
const isSubmitted = ref(false)
const error = ref('')

const lastNameRef = ref<{ focus: () => void } | null>(null)
const emailRef = ref<{ focus: () => void } | null>(null)
const passwordRef = ref<InstanceType<typeof PasswordField> | null>(null)
const confirmPasswordRef = ref<InstanceType<typeof PasswordField> | null>(null)

const progress = useRegistrationProgress({
  firstName,
  lastName,
  email,
  password,
  confirmPassword
})

const { isRegistrationClosed, allowedEmailDomains } = useInstanceConfig()

// Если администратор ограничил домены, проверяем адрес сразу, не дожидаясь ответа сервера
const isEmailDomainAllowed = computed(() => {
  if (allowedEmailDomains.value.length === 0) return true
  const domain = email.value.trim().toLowerCase().split('@').pop() ?? ''
  return allowedEmailDomains.value.includes(domain)
})

async function handleRegister() {
  // При попытке сабмита "трогаем" все поля, чтобы подсветить ошибки, если они есть
  firstNameTouched.value = true
  lastNameTouched.value = true
  emailTouched.value = true
  passwordTouched.value = true
  confirmPasswordTouched.value = true

  if (!progress.isFormValid.value || !isEmailDomainAllowed.value || isLoading.value) return
  error.value = ''
  isLoading.value = true

  try {
    const payload: RegisterRequest = {
      firstName: normalizePersonName(firstName.value),
      lastName: normalizePersonName(lastName.value),
      email: email.value.trim(),
      password: password.value
    }
    await api.post('/auth/register', payload)
    isSubmitted.value = true
  } catch (err: unknown) {
    error.value = getApiErrorMessage(err) || t('auth.registerError')
  } finally {
    isLoading.value = false
  }
}

</script>

<template>
  <div class="auth-wrapper">
    <VerifyEmailPending v-if="isSubmitted" :email="email" @back="router.push('/login')" />

    <div v-else-if="isRegistrationClosed" class="auth-card-pending text-center">
      <AuthStatusIcon tone="info" icon="mdi-lock-outline" />
      <h2 class="text-h5 font-weight-bold mb-2">{{ t('auth.registrationClosedTitle') }}</h2>
      <p class="text-medium-emphasis text-body-2 mb-6">{{ t('auth.registrationClosedDesc') }}</p>

      <RouterLink to="/login" class="back-link">{{ t('auth.backToLogin') }}</RouterLink>
    </div>

    <div v-else class="auth-card-wide">
      <!-- Форма -->
      <div class="form-column pa-6 pa-sm-8">
        <div class="d-flex align-center ga-2 mb-1">
          <img src="/temly-icon.svg" alt="" class="auth-logo" />
          <h2 class="text-h5 font-weight-bold">{{ t('auth.registerTitle') }}</h2>
        </div>
        <p class="text-body-2 text-medium-emphasis mb-6">{{ t('auth.registerSubtitle') }}</p>

        <form @submit.prevent="handleRegister" class="form">
          <v-alert v-if="error" type="error" variant="tonal" class="mb-2">{{ error }}</v-alert>

          <FormControls fill="light">
            <div class="d-flex flex-column ga-3">
              <div>
                <label for="register-first-name" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.namePrompt') }}</label>
                <div class="register-name-fields">
                  <v-text-field
                    id="register-first-name"
                    v-model="firstName"
                    :aria-label="t('auth.firstName')"
                    placeholder="Иван"
                    autofocus
                    hide-details="auto"
                    :error="firstNameTouched && !progress.isFirstNameValid.value"
                    :error-messages="firstNameTouched && !progress.isFirstNameValid.value ? [t('auth.nameInvalid')] : []"
                    @blur="firstNameTouched = true"
                    @keydown.enter.prevent="lastNameRef?.focus()"
                  />
                  <v-text-field
                    id="register-last-name"
                    ref="lastNameRef"
                    v-model="lastName"
                    :aria-label="t('auth.lastName')"
                    placeholder="Иванов"
                    hide-details="auto"
                    :error="lastNameTouched && !progress.isLastNameValid.value"
                    :error-messages="lastNameTouched && !progress.isLastNameValid.value ? [t('auth.nameInvalid')] : []"
                    @blur="lastNameTouched = true"
                    @keydown.enter.prevent="emailRef?.focus()"
                  />
                </div>
              </div>

              <div>
                <label for="register-email" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.email') }}</label>
                <v-text-field
                  id="register-email"
                  ref="emailRef"
                  v-model="email"
                  type="email"
                  placeholder="name@example.com"
                  hide-details="auto"
                  :error="emailTouched && (!progress.isEmailValid.value || !isEmailDomainAllowed)"
                  :error-messages="emailTouched && !progress.isEmailValid.value ? [t('auth.invalidEmail')] : emailTouched && !isEmailDomainAllowed ? [t('auth.emailDomainNotAllowed')] : []"
                  @blur="emailTouched = true"
                  @keydown.enter.prevent="passwordRef?.focus()"
                />
              </div>

              <div>
                <label for="register-password" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.password') }}</label>
                <PasswordField
                  id="register-password"
                  ref="passwordRef"
                  v-model="password"
                  v-model:visible="showPassword"
                  :aria-label="t('auth.password')"
                  :invalid="!!(passwordTouched && (progress.passwordStrength.value === 'weak' || progress.passwordLengthError.value))"
                  :error-messages="[progress.passwordLengthError.value === 'long' ? t('auth.passwordTooLong') : t('auth.passwordTooWeak')]"
                  @blur="passwordTouched = true"
                  @keydown.enter.prevent="confirmPasswordRef?.focus()"
                />
              </div>

              <div>
                <label for="register-confirm-password" class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.confirmPassword') }}</label>
                <PasswordField
                  id="register-confirm-password"
                  ref="confirmPasswordRef"
                  v-model="confirmPassword"
                  v-model:visible="showPassword"
                  :aria-label="t('auth.confirmPassword')"
                  :invalid="confirmPasswordTouched && !progress.isPasswordMatch.value"
                  :error-messages="[t('auth.passwordsMismatch')]"
                  @blur="confirmPasswordTouched = true"
                  @keydown.enter.prevent="handleRegister"
                />
              </div>
            </div>
          </FormControls>

          <BaseButton
            kind="primary"
            type="submit"
            block
            :loading="isLoading"
            :disabled="!progress.isFormValid.value || !isEmailDomainAllowed"
          >
            {{ t('auth.registerBtn') }}
          </BaseButton>

          <p class="switch-link mt-4 mb-0 text-center text-caption text-medium-emphasis">
            {{ t('auth.hasAccount') }}
            <RouterLink to="/login" class="text-primary font-weight-medium text-decoration-none ml-1">
              {{ t('auth.toLogin') }}
            </RouterLink>
          </p>
        </form>
      </div>

      <!-- Боковая панель -->
      <div class="panel-column">
        <RegisterProgressPanel
          :progress-percent="progress.progressPercent.value"
          :is-name-valid="progress.isNameValid.value"
          :is-email-valid="progress.isEmailValid.value"
          :is-password-valid="progress.isPasswordValid.value"
          :password-strength="progress.passwordStrength.value"
          :strength-score="progress.strengthScore.value"
          :has-min-length="progress.hasMinLength.value"
          :has-letter="progress.hasLetter.value"
          :has-mixed-case="progress.hasMixedCase.value"
          :has-digit="progress.hasDigit.value"
          :has-special="progress.hasSpecial.value"
          :is-password-match="progress.isPasswordMatch.value"
        />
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
  padding: 1.5rem;
}

.auth-card-pending {
  width: 100%;
  max-width: 440px;
  padding: 2.5rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
}

.auth-card-wide {
  width: 100%;
  max-width: 820px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
  box-shadow: 0 10px 36px rgba(0, 0, 0, 0.3);
  display: flex;
  overflow: hidden;
}

.auth-logo {
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
}

.form-column {
  flex: 1 1 55%;
}

.panel-column {
  flex: 1 1 45%;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}

.register-name-fields {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  align-items: start;
  gap: var(--space-3);
}

.text-primary {
  color: var(--primary);
}

.back-link {
  display: inline-block;
  color: var(--text-secondary);
  font-size: 0.9rem;
  text-decoration: none;
}

.back-link:hover {
  color: var(--text-primary);
}

@media (max-width: 768px) {
  .auth-card-wide {
    flex-direction: column-reverse;
    max-width: 440px;
  }
  .panel-column :deep(.progress-panel) {
    border-left: none;
    border-bottom: 1px solid var(--border);
  }
}
</style>
