<script setup lang="ts">
import { getApiErrorData, getApiErrorStatus } from '@/common/api/errors'
import { ref } from 'vue'
import { useRouter, useRoute, RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useInstanceConfig } from '@/modules/auth/composables/useInstanceConfig'
import VerifyEmailPending from '@/modules/auth/components/VerifyEmailPending.vue'
import PasswordField from '@/common/components/PasswordField.vue'
import FormControls from '@/common/components/FormControls.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import type { AuthResponse } from '@/modules/auth/types'

const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const email = ref('')
const password = ref('')
const isLoading = ref(false)
const error = ref('')

const isNotVerified = ref(false)
// Ссылку на регистрацию не показываем, пока настройки не получены, и если регистрация закрыта
const { isPending: isConfigPending, isRegistrationClosed } = useInstanceConfig()

async function handleLogin() {
  error.value = ''
  isNotVerified.value = false
  isLoading.value = true

  try {
    const res = await api.post<AuthResponse>('/auth/login', {
      email: email.value.trim(),
      password: password.value
    })
    auth.saveAuth(res.data)
    await auth.fetchUser()

    const redirectPath = (route.query.redirect as string) || '/'
    router.push(redirectPath)
  } catch (err: unknown) {
    const data = getApiErrorData<{ code?: string; message?: string }>(err)
    if (getApiErrorStatus(err) === 403 && data?.code === 'USER_NOT_VERIFIED') {
      isNotVerified.value = true
    } else {
      error.value = data?.message || t('auth.loginError')
    }
  } finally {
    isLoading.value = false
  }
}

</script>

<template>
  <div class="auth-wrapper">
    <!-- Неподтверждённая почта: сразу показываем экран подтверждения вместо формы -->
    <VerifyEmailPending
      v-if="isNotVerified"
      :email="email.trim()"
      @back="isNotVerified = false"
    />

    <div v-else class="auth-card">
      <div class="d-flex align-center ga-2 mb-1">
        <img src="/temly-icon.svg" alt="" class="auth-logo" />
        <h2 class="text-h5 font-weight-bold">{{ t('auth.loginTitle') }}</h2>
      </div>
      <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.loginSubtitle') }}</p>

      <form @submit.prevent="handleLogin" class="form">
        <v-alert v-if="error" type="error" variant="tonal" class="mb-2">{{ error }}</v-alert>

        <FormControls fill="light">
          <div class="d-flex flex-column ga-3">
            <div>
              <label for="login-email" class="d-block text-caption text-medium-emphasis mb-1">{{ t('auth.email') }}</label>
              <v-text-field id="login-email" v-model="email" type="email" required placeholder="ivan@example.com" hide-details />
            </div>

            <div>
              <label for="login-password" class="d-block text-caption text-medium-emphasis mb-1">{{ t('auth.password') }}</label>
              <PasswordField id="login-password" v-model="password" :aria-label="t('auth.password')" required />
              <div class="forgot-row">
                <RouterLink to="/forgot-password" class="forgot-link text-caption text-primary">
                  {{ t('auth.forgotPassword') }}
                </RouterLink>
              </div>
            </div>
          </div>
        </FormControls>

        <BaseButton
          type="submit"
          kind="primary"
          block
          :loading="isLoading"
        >
          {{ t('auth.loginBtn') }}
        </BaseButton>

        <p v-if="!isConfigPending && !isRegistrationClosed" class="switch-link mt-4 mb-0">
          {{ t('auth.noAccount') }}
          <RouterLink to="/register" class="text-primary font-weight-medium">
            {{ t('auth.toRegister') }}
          </RouterLink>
        </p>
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
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.25);
}

.auth-logo {
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
}

.form {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.switch-link {
  text-align: center;
  font-size: 0.9rem;
}

.forgot-row {
  display: flex;
  justify-content: flex-end;
  margin-top: 0.4rem;
}

.forgot-link {
  text-decoration: none;
}

.forgot-link:hover {
  text-decoration: underline;
}

.text-primary {
  color: var(--primary);
  text-decoration: none;
}

.text-primary:hover {
  text-decoration: underline;
}
</style>
