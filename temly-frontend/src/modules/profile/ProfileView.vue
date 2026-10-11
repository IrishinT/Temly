<script setup lang="ts">
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useNotificationStore } from '@/common/stores/notification'
import type { ChangePasswordRequest } from '@/modules/auth/types'

const { t } = useI18n()
const auth = useAuthStore()
const notify = useNotificationStore()

const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const isChanging = ref(false)
const changeError = ref('')

async function handleChangePassword() {
  changeError.value = ''

  if (newPassword.value !== confirmPassword.value) {
    changeError.value = t('auth.passwordsMismatch')
    return
  }

  isChanging.value = true
  try {
    const payload: ChangePasswordRequest = {
      currentPassword: currentPassword.value,
      newPassword: newPassword.value
    }
    await api.post('/auth/change-password', payload)
    notify.success(t('profile.passwordUpdated'))
    currentPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
  } catch (err: any) {
    const data = err.response?.data
    if (data?.code === 'PASSWORD_MISMATCH') {
      changeError.value = t('profile.passwordMismatch')
    } else {
      changeError.value = data?.message || t('common.errors.server')
    }
  } finally {
    isChanging.value = false
  }
}
</script>

<template>
  <div class="profile-view">
    <header class="mb-6">
      <h2 class="d-flex align-center ga-2 mb-0">
        <v-icon icon="mdi-account-circle-outline" size="28" color="primary" />
        <span>{{ t('profile.title') }}</span>
      </h2>
    </header>

    <!-- Карточка 1: Личная информация -->
    <v-card class="bg-surface rounded-xl border pa-6 mb-6" elevation="0">
      <h3 class="text-h6 font-weight-bold mb-4">{{ t('profile.personalInfo') }}</h3>
      <v-divider class="mb-5"></v-divider>

      <div class="d-flex align-center ga-4 mb-5">
        <v-avatar color="var(--accent-bg)" size="56">
          <span class="text-primary font-weight-bold text-h6">
            {{ auth.initials }}
          </span>
        </v-avatar>
        <div>
          <div class="text-h6 font-weight-bold">{{ auth.fullName }}</div>
          <div class="text-caption text-medium-emphasis">{{ auth.user?.email }}</div>
        </div>
      </div>

      <div class="info-grid">
        <div class="info-item">
          <span class="label">{{ t('auth.firstName') }}</span>
          <span class="value">{{ auth.user?.firstName || '—' }}</span>
        </div>
        <div class="info-item">
          <span class="label">{{ t('auth.lastName') }}</span>
          <span class="value">{{ auth.user?.lastName || '—' }}</span>
        </div>
        <div class="info-item">
          <span class="label">{{ t('auth.email') }}</span>
          <span class="value">{{ auth.user?.email }}</span>
        </div>
        <div class="info-item">
          <span class="label">{{ t('profile.status') }}</span>
          <span class="value">
            <v-chip
              v-if="auth.user?.isVerified"
              size="x-small"
              color="success"
              variant="tonal"
              class="font-weight-bold"
            >
              {{ t('profile.verified') }}
            </v-chip>
            <v-chip
              v-else
              size="x-small"
              color="warning"
              variant="tonal"
              class="font-weight-bold"
            >
              {{ t('profile.unverified') }}
            </v-chip>
          </span>
        </div>
      </div>
    </v-card>

    <!-- Карточка 2: Безопасность и смена пароля -->
    <v-card class="bg-surface rounded-xl border pa-6" elevation="0">
      <h3 class="text-h6 font-weight-bold mb-2 d-flex align-center ga-2">
        <v-icon icon="mdi-shield-lock-outline" size="22" color="primary" />
        {{ t('profile.security') }}
      </h3>
      <p class="text-caption text-medium-emphasis mb-4">
        {{ t('profile.changePasswordDesc') }}
      </p>

      <v-divider class="mb-5"></v-divider>

      <form @submit.prevent="handleChangePassword" class="password-form">
        <div v-if="changeError" class="error-msg pa-2 rounded mb-3">
          {{ changeError }}
        </div>

        <div class="input-group">
          <label class="text-caption text-medium-emphasis mb-1 font-weight-medium">
            {{ t('profile.currentPassword') }}
          </label>
          <input
            v-model="currentPassword"
            type="password"
            required
            class="custom-input"
          />
        </div>

        <div class="input-group">
          <label class="text-caption text-medium-emphasis mb-1 font-weight-medium">
            {{ t('profile.newPasswordMin') }}
          </label>
          <input
            v-model="newPassword"
            type="password"
            required
            minlength="6"
            class="custom-input"
          />
        </div>

        <div class="input-group">
          <label class="text-caption text-medium-emphasis mb-1 font-weight-medium">
            {{ t('auth.confirmPassword') }}
          </label>
          <input
            v-model="confirmPassword"
            type="password"
            required
            minlength="6"
            class="custom-input"
          />
        </div>

        <div>
          <v-btn
            type="submit"
            color="primary"
            variant="flat"
            class="text-none font-weight-bold px-5 rounded-lg"
            :loading="isChanging"
            :disabled="!currentPassword || !newPassword || !confirmPassword"
          >
            {{ t('profile.savePassword') }}
          </v-btn>
        </div>
      </form>
    </v-card>
  </div>
</template>

<style scoped>
.profile-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface {
  background: var(--code-bg) !important;
}

.text-primary {
  color: var(--accent);
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 1.25rem;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.info-item .label {
  font-size: 0.75rem;
  color: var(--text);
  text-transform: uppercase;
  letter-spacing: 0.05em;
}

.info-item .value {
  font-size: 0.95rem;
  font-weight: 500;
  color: var(--text-h);
}

.password-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  max-width: 380px;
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

.error-msg {
  background: rgba(239, 68, 68, 0.1);
  border: 1px solid rgba(239, 68, 68, 0.3);
  color: #ef4444;
  font-size: 0.85rem;
}
</style>