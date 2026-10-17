<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'

const { t } = useI18n()

const email = ref('')
const isLoading = ref(false)
const isSubmitted = ref(false)
const error = ref('')

async function handleSubmit() {
  if (!email.value.trim()) return
  isLoading.value = true
  error.value = ''
  try {
    await api.post('/auth/forgot-password', { email: email.value.trim() })
    isSubmitted.value = true
  } catch (err: any) {
    error.value = err.response?.data?.message || t('common.errors.server')
  } finally {
    isLoading.value = false
  }
}
</script>

<template>
  <div class="auth-wrapper">
    <div class="auth-card">
      <div v-if="isSubmitted" class="text-center py-2">
        <div class="icon-circle mb-4">
          <v-icon icon="mdi-email-fast-outline" size="40" color="primary" />
        </div>
        <h2 class="text-h6 font-weight-bold mb-2">{{ t('auth.resetLinkSentTitle') }}</h2>
        <p class="text-body-2 text-medium-emphasis mb-6">
          {{ t('auth.resetLinkSent') }}
        </p>
        <RouterLink to="/login" class="btn-link">
          {{ t('auth.backToLogin') }}
        </RouterLink>
      </div>

      <div v-else>
        <h2 class="text-h5 font-weight-bold mb-1">{{ t('auth.forgotPasswordTitle') }}</h2>
        <p class="text-caption text-medium-emphasis mb-4">{{ t('auth.forgotPasswordDesc') }}</p>

        <form @submit.prevent="handleSubmit" class="form">
          <div v-if="error" class="error-msg pa-2 rounded mb-2">{{ error }}</div>

          <div>
            <label class="text-caption text-medium-emphasis">{{ t('auth.email') }}</label>
            <input v-model="email" type="email" required placeholder="ivan@example.com" />
          </div>

          <v-btn
            type="submit"
            color="primary"
            block
            class="text-none font-weight-bold mt-2"
            :loading="isLoading"
          >
            {{ t('auth.sendResetLink') }}
          </v-btn>

          <p class="switch-link mt-4 mb-0">
            <RouterLink to="/login" class="text-medium-emphasis">
              {{ t('auth.backToLogin') }}
            </RouterLink>
          </p>
        </form>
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
  max-width: 400px;
  padding: 2.25rem;
  background: var(--code-bg);
  border: 1px solid var(--border);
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
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}

input:focus {
  border-color: var(--accent);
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

.switch-link, .btn-link {
  text-align: center;
  font-size: 0.9rem;
  text-decoration: none;
}
</style>