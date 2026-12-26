<script setup lang="ts">
import { getApiErrorData, getApiErrorStatus } from '@/common/api/errors'
import { ref } from 'vue'
import { useRouter, useRoute, RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useInstanceConfig } from '@/modules/auth/composables/useInstanceConfig'
import VerifyEmailPending from '@/modules/auth/components/VerifyEmailPending.vue'
import PasswordInput from '@/common/components/PasswordInput.vue'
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
      <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.loginTitle') }}</h2>
      <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.loginSubtitle') }}</p>

      <form @submit.prevent="handleLogin" class="form">
        <div v-if="error" class="error-msg pa-2 rounded mb-2">
          {{ error }}
        </div>

        <div>
          <label class="text-caption text-medium-emphasis">{{ t('auth.email') }}</label>
          <input v-model="email" type="email" required placeholder="ivan@example.com" />
        </div>

        <div>
          <label class="text-caption text-medium-emphasis">{{ t('auth.password') }}</label>
          <PasswordInput v-model="password" required />
          <div class="forgot-row">
            <RouterLink to="/forgot-password" class="forgot-link text-caption text-primary">
              {{ t('auth.forgotPassword') }}
            </RouterLink>
          </div>
        </div>

        <v-btn
          type="submit"
          color="primary"
          block
          class="text-none font-weight-bold mt-2"
          :loading="isLoading"
        >
          {{ t('auth.loginBtn') }}
        </v-btn>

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
  background: var(--ui-kit-surface);
  border: 1px solid var(--ui-kit-border);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.25);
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
  color: var(--ui-kit-primary);
  text-decoration: none;
}

.text-primary:hover {
  text-decoration: underline;
}
</style>
