<script setup lang="ts">
import { ref, computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { normalizePersonName } from '@/common/utils/validation'
import type { RegisterRequest } from '@/modules/auth/types'
import { useRegistrationProgress } from './composables/useRegistrationProgress'
import { useResendVerification } from './composables/useResendVerification'
import { useInstanceConfig } from './composables/useInstanceConfig'
import RegisterProgressPanel from './components/RegisterProgressPanel.vue'

const { t } = useI18n()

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

const lastNameRef = ref<HTMLInputElement | null>(null)
const emailRef = ref<HTMLInputElement | null>(null)
const passwordRef = ref<HTMLInputElement | null>(null)
const confirmPasswordRef = ref<HTMLInputElement | null>(null)

const progress = useRegistrationProgress({
  firstName,
  lastName,
  email,
  password,
  confirmPassword
})

const { isResending, cooldown: resendCooldown, resend } = useResendVerification()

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
  } catch (err: any) {
    error.value = err.response?.data?.message || t('auth.registerError')
  } finally {
    isLoading.value = false
  }
}

function handleResendEmail() {
  resend(email.value.trim())
}
</script>

<template>
  <div class="auth-wrapper">
    <div v-if="isSubmitted" class="auth-card-pending text-center">
      <div class="icon-circle mb-4">
        <v-icon icon="mdi-email-check-outline" size="40" color="primary" />
      </div>
      <h2 class="text-h5 font-weight-bold mb-2">{{ t('auth.verifyEmailTitle') }}</h2>
      <p class="text-medium-emphasis text-body-2 mb-4">
        {{ t('auth.verifyEmailDesc') }}<br />
        <strong class="text-h">{{ email }}</strong>
      </p>
      <p class="text-caption text-medium-emphasis mb-6">{{ t('auth.checkInbox') }}</p>

      <v-btn block variant="tonal" color="primary" class="text-none font-weight-bold mb-3" :loading="isResending" :disabled="resendCooldown > 0" @click="handleResendEmail">
        <span v-if="resendCooldown > 0">{{ t('auth.resendWait', { n: resendCooldown }) }}</span>
        <span v-else>{{ t('auth.resendBtn') }}</span>
      </v-btn>

      <RouterLink to="/login" class="back-link">{{ t('auth.backToLogin') }}</RouterLink>
    </div>

    <div v-else-if="isRegistrationClosed" class="auth-card-pending text-center">
      <div class="icon-circle mb-4">
        <v-icon icon="mdi-lock-outline" size="40" color="primary" />
      </div>
      <h2 class="text-h5 font-weight-bold mb-2">{{ t('auth.registrationClosedTitle') }}</h2>
      <p class="text-medium-emphasis text-body-2 mb-6">{{ t('auth.registrationClosedDesc') }}</p>

      <RouterLink to="/login" class="back-link">{{ t('auth.backToLogin') }}</RouterLink>
    </div>

    <div v-else class="auth-card-wide">
      <!-- Форма -->
      <div class="form-column pa-6 pa-sm-8">
        <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.registerTitle') }}</h2>
        <p class="text-body-2 text-medium-emphasis mb-6">{{ t('auth.registerSubtitle') }}</p>

        <form @submit.prevent="handleRegister" class="form">
          <div v-if="error" class="error-msg pa-2 rounded mb-2">{{ error }}</div>

          <!-- Имя и фамилия -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('auth.namePrompt') }}
            </label>
            <div class="d-flex ga-3 align-start">
              <div class="flex-1-1">
                <input 
                  v-model="firstName" 
                  type="text" 
                  class="custom-input" 
                  :class="{ 'is-invalid': firstNameTouched && !progress.isFirstNameValid.value }"
                  placeholder="Иван"
                  autofocus
                  @blur="firstNameTouched = true"
                  @keydown.enter.prevent="lastNameRef?.focus()"
                />
                <div v-if="firstNameTouched && !progress.isFirstNameValid.value" class="field-error">
                  {{ t('auth.nameInvalid') }}
                </div>
              </div>

              <div class="flex-1-1">
                <input 
                  ref="lastNameRef" 
                  v-model="lastName" 
                  type="text" 
                  class="custom-input" 
                  :class="{ 'is-invalid': lastNameTouched && !progress.isLastNameValid.value }"
                  placeholder="Иванов"
                  @blur="lastNameTouched = true"
                  @keydown.enter.prevent="emailRef?.focus()"
                />
                <div v-if="lastNameTouched && !progress.isLastNameValid.value" class="field-error">
                  {{ t('auth.nameInvalid') }}
                </div>
              </div>
            </div>
          </div>

          <!-- Email -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.email') }}</label>
            <input 
              ref="emailRef" 
              v-model="email" 
              type="email" 
              class="custom-input" 
              :class="{ 'is-invalid': emailTouched && (!progress.isEmailValid.value || !isEmailDomainAllowed) }"
              placeholder="name@example.com" 
              @blur="emailTouched = true"
              @keydown.enter.prevent="passwordRef?.focus()" 
            />
            <div v-if="emailTouched && !progress.isEmailValid.value" class="field-error">
              {{ t('auth.invalidEmail') }}
            </div>
            <div v-else-if="emailTouched && !isEmailDomainAllowed" class="field-error">
              {{ t('auth.emailDomainNotAllowed') }}
            </div>
          </div>

          <!-- Пароль -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.password') }}</label>
            <div class="input-wrapper">
              <input
                ref="passwordRef"
                v-model="password"
                :type="showPassword ? 'text' : 'password'"
                class="custom-input pr-10"
                :class="{ 'is-invalid': passwordTouched && (progress.passwordStrength.value === 'weak' || progress.passwordLengthError.value) }"
                @blur="passwordTouched = true"
                @keydown.enter.prevent="confirmPasswordRef?.focus()"
              />
              <v-btn
                :icon="showPassword ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
                variant="text"
                size="small"
                class="password-toggle"
                @click="showPassword = !showPassword"
              />
            </div>
            <div v-if="passwordTouched && progress.passwordLengthError.value === 'long'" class="field-error">
              {{ t('auth.passwordTooLong') }}
            </div>
            <div v-else-if="passwordTouched && progress.passwordStrength.value === 'weak'" class="field-error">
              {{ t('auth.passwordTooWeak') }}
            </div>
          </div>

          <!-- Подтверждение пароля -->
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">{{ t('auth.confirmPassword') }}</label>
            <div class="input-wrapper">
              <input
                ref="confirmPasswordRef"
                v-model="confirmPassword"
                :type="showPassword ? 'text' : 'password'"
                class="custom-input pr-10"
                :class="{ 'is-invalid': confirmPasswordTouched && !progress.isPasswordMatch.value }"
                @blur="confirmPasswordTouched = true"
                @keydown.enter.prevent="handleRegister"
              />
            </div>
            <div v-if="confirmPasswordTouched && !progress.isPasswordMatch.value" class="field-error">
              {{ t('auth.passwordsMismatch') }}
            </div>
          </div>

          <v-btn
            type="submit"
            color="primary"
            variant="flat"
            block
            size="large"
            class="text-none font-weight-bold mt-2"
            :loading="isLoading"
            :disabled="!progress.isFormValid.value || !isEmailDomainAllowed"
            :class="{ 'btn-disabled': !progress.isFormValid.value || !isEmailDomainAllowed }"
          >
            {{ t('auth.registerBtn') }}
          </v-btn>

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
          :has-mixed-case="progress.hasMixedCase.value"
          :has-digit-or-special="progress.hasDigitOrSpecial.value"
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

.auth-card-wide {
  width: 100%;
  max-width: 820px;
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 16px;
  box-shadow: 0 10px 36px rgba(0, 0, 0, 0.3);
  display: flex;
  overflow: hidden;
}

.form-column {
  flex: 1 1 55%;
}

.panel-column {
  flex: 1 1 45%;
}

.auth-card-pending {
  width: 100%;
  max-width: 440px;
  padding: 2.5rem;
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 16px;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 1.1rem;
}

.input-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.password-toggle {
  position: absolute;
  right: 6px;
  color: var(--text);
}

.password-toggle:hover {
  color: var(--text-h);
}

.custom-input {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
  transition: border-color 0.2s;
}

.custom-input.pr-10 {
  padding-right: 2.5rem;
}

.custom-input:focus {
  border-color: var(--accent);
}

/* Стилизация невалидного поля */
.custom-input.is-invalid {
  border-color: rgba(239, 68, 68, 0.5);
}

.custom-input.is-invalid:focus {
  border-color: #ef4444;
}

/* Инлайн текст ошибки под полем */
.field-error {
  color: #ef4444;
  font-size: 0.75rem;
  margin-top: 0.3rem;
  font-weight: 500;
}

.text-primary {
  color: var(--accent);
}

.text-h {
  color: var(--text-h);
}

.btn-disabled {
  opacity: 0.4 !important;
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

.back-link {
  display: inline-block;
  color: var(--text);
  font-size: 0.9rem;
  text-decoration: none;
}

.back-link:hover {
  color: var(--text-h);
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