<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import type { AuthResponse, VerifyEmailRequest } from '@/modules/auth/types'
import AuthStatusIcon from '@/common/components/AuthStatusIcon.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const state = ref<'loading' | 'success' | 'error'>('loading')
const errorMessage = ref('')

onMounted(async () => {
  const token = route.query.token as string

  if (!token) {
    state.value = 'error'
    errorMessage.value = t('auth.verifyFailed')
    return
  }

  try {
    const payload: VerifyEmailRequest = { token }
    const res = await api.post<AuthResponse>('/auth/verify-email', payload)

    // Автологин: сохраняем токен и профиль
    auth.saveAuth(res.data)
    await auth.fetchUser()

    state.value = 'success'
    setTimeout(() => {
      router.push('/')
    }, 2000)
  } catch (err: unknown) {
    state.value = 'error'
    errorMessage.value = getApiErrorMessage(err) || t('auth.verifyFailed')
  }
})
</script>

<template>
  <div class="auth-wrapper">
    <div class="auth-card text-center">
      <!-- 1. Процесс верификации -->
      <div v-if="state === 'loading'" class="py-4">
        <LoadingIndicator :size="48" class="mb-4" />
        <h3 class="text-h6 font-weight-bold mb-1">{{ t('auth.verifying') }}</h3>
      </div>

      <!-- 2. Успех -->
      <div v-else-if="state === 'success'" class="py-4">
        <AuthStatusIcon tone="success" icon="mdi-check-decagram" />
        <h3 class="text-h6 font-weight-bold mb-2">{{ t('auth.verifiedSuccess') }}</h3>
        <p class="text-caption text-medium-emphasis mb-0">
          {{ t('auth.redirecting') }}
        </p>
      </div>

      <!-- 3. Ошибка -->
      <div v-else class="py-4">
        <AuthStatusIcon tone="error" icon="mdi-alert-circle-outline" />
        <h3 class="text-h6 font-weight-bold mb-2">{{ t('auth.verifyFailedTitle') }}</h3>
        <p class="text-body-2 text-medium-emphasis mb-5">
          {{ errorMessage }}
        </p>
        <BaseButton to="/login" kind="primary" block>
          {{ t('auth.backToLogin') }}
        </BaseButton>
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
  max-width: 420px;
  padding: 2.5rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
}

</style>
