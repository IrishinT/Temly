<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useNotificationStore } from '@/common/stores/notification'
import { isValidPersonName, normalizePersonName } from '@/common/utils/validation'
import ChangePasswordDialog from './components/ChangePasswordDialog.vue'
import AccountClosureDialog from './components/AccountClosureDialog.vue'

const { t } = useI18n()
const auth = useAuthStore()
const notify = useNotificationStore()

const firstName = ref('')
const lastName = ref('')
const isSaving = ref(false)

const isChangePasswordDialogOpen = ref(false)
const isAccountClosureOpen = ref(false)

// Синхронизируем инпуты при загрузке или обновлении пользователя
watch(
  () => auth.user,
  (user) => {
    if (user) {
      firstName.value = user.firstName || ''
      lastName.value = user.lastName || ''
    }
  },
  { immediate: true }
)

const isChanged = computed(() => {
  const currentFirst = auth.user?.firstName || ''
  const currentLast = auth.user?.lastName || ''
  return (
    firstName.value.trim() !== currentFirst ||
    lastName.value.trim() !== currentLast
  )
})

const isFirstNameValid = computed(() => isValidPersonName(firstName.value))
const isLastNameValid = computed(() => isValidPersonName(lastName.value))
const isValid = computed(() => isFirstNameValid.value && isLastNameValid.value)

async function handleSave() {
  if (!isChanged.value || !isValid.value || isSaving.value) return

  isSaving.value = true
  try {
    await auth.updateProfile({
      firstName: normalizePersonName(firstName.value),
      lastName: normalizePersonName(lastName.value)
    })
    notify.success(t('profile.savedSuccess'))
  } catch (err: unknown) {
    notify.error(getApiErrorMessage(err) || t('profile.saveError'))
  } finally {
    isSaving.value = false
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

    <!-- Карточка 1: Личная информация (Редактируемая) -->
    <v-card class="bg-surface rounded-xl border pa-6 mb-6" elevation="0">
      <h3 class="text-h6 font-weight-bold mb-4">{{ t('profile.personalInfo') }}</h3>
      <v-divider class="mb-5"></v-divider>

      <form @submit.prevent="handleSave" class="profile-form">
        <!-- Сетка: Имя и Фамилия -->
        <div class="d-flex ga-4 flex-wrap flex-sm-nowrap">
          <div class="flex-1-1">
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('auth.firstName') }}
            </label>
            <input
              v-model="firstName"
              type="text"
              maxlength="100"
              required
              class="custom-input"
              :class="{ 'is-invalid': firstName && !isFirstNameValid }"
            />
            <div v-if="firstName && !isFirstNameValid" class="field-error">
              {{ t('auth.nameInvalid') }}
            </div>
          </div>

          <div class="flex-1-1">
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              {{ t('auth.lastName') }}
            </label>
            <input
              v-model="lastName"
              type="text"
              maxlength="100"
              required
              class="custom-input"
              :class="{ 'is-invalid': lastName && !isLastNameValid }"
            />
            <div v-if="lastName && !isLastNameValid" class="field-error">
              {{ t('auth.nameInvalid') }}
            </div>
          </div>
        </div>

        <!-- Email (только для чтения) -->
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
            {{ t('auth.email') }}
          </label>
          <input
            :value="auth.user?.email || ''"
            type="email"
            class="custom-input"
            disabled
          />
        </div>

        <!-- Кнопка сохранения -->
        <div class="pt-2">
          <v-btn
            type="submit"
            color="primary"
            variant="flat"
            class="text-none font-weight-bold px-5 rounded-lg action-btn"
            :loading="isSaving"
            :disabled="!isChanged || !isValid || isSaving"
          >
            {{ t('common.save') }}
          </v-btn>
        </div>
      </form>
    </v-card>

    <!-- Карточка 2: Опасная зона -->
    <v-card class="bg-surface rounded-xl border danger-zone-card pa-6" elevation="0">
      <h3 class="text-h6 font-weight-bold text-error mb-2 d-flex align-center ga-2">
        <v-icon icon="mdi-alert-octagon-outline" size="22" color="error" />
        {{ t('settings.dangerZone') }}
      </h3>
      <p class="text-caption text-medium-emphasis mb-4">
        {{ t('profile.dangerZoneDesc') }}
      </p>

      <v-divider class="mb-5"></v-divider>

      <!-- Пункт 1: Смена пароля -->
      <div class="d-flex align-center justify-space-between flex-wrap ga-4">
        <div>
          <div class="font-weight-bold text-body-1">{{ t('profile.changePassword') }}</div>
          <div class="text-caption text-medium-emphasis">
            {{ t('profile.changePasswordActionDesc') }}
          </div>
        </div>

        <v-btn
          color="error"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg"
          prepend-icon="mdi-key-outline"
          @click="isChangePasswordDialogOpen = true"
        >
          {{ t('profile.changePasswordBtn') }}
        </v-btn>
      </div>

      <v-divider class="my-4"></v-divider>

      <div class="d-flex align-center justify-space-between flex-wrap ga-4">
        <div>
          <div class="font-weight-bold text-body-1">{{ t('accountClosure.actionTitle') }}</div>
          <div class="text-caption text-medium-emphasis">{{ t('accountClosure.actionDesc') }}</div>
        </div>
        <v-btn color="error" variant="tonal" class="text-none font-weight-bold px-4 rounded-lg"
          prepend-icon="mdi-account-remove-outline" @click="isAccountClosureOpen = true">
          {{ t('accountClosure.actionButton') }}
        </v-btn>
      </div>

      <v-divider class="my-4"></v-divider>

      <!-- Пункт 2: Выход из аккаунта -->
      <div class="d-flex align-center justify-space-between flex-wrap ga-4">
        <div>
          <div class="font-weight-bold text-body-1">{{ t('profile.logoutTitle') }}</div>
          <div class="text-caption text-medium-emphasis">
            {{ t('profile.logoutDesc') }}
          </div>
        </div>

        <v-btn
          color="error"
          variant="tonal"
          class="text-none font-weight-bold px-4 rounded-lg"
          prepend-icon="mdi-logout"
          @click="auth.logout()"
        >
          {{ t('profile.logoutBtn') }}
        </v-btn>
      </div>
    </v-card>

    <!-- Модальное окно смены пароля -->
    <ChangePasswordDialog v-model="isChangePasswordDialogOpen" />
    <AccountClosureDialog v-model="isAccountClosureOpen" />
  </div>
</template>

<style scoped>
.profile-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.profile-form {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
  max-width: 680px;
}

.custom-input {
  width: 100%;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
  transition: border-color 0.2s;
}

.custom-input:focus {
  border-color: var(--ui-kit-primary);
}

.custom-input:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.action-btn {
  height: 40px !important;
}

.danger-zone-card {
  border-color: rgba(239, 68, 68, 0.3) !important;
}

.custom-input.is-invalid {
  border-color: #ef4444;
}

.field-error {
  margin-top: 0.35rem;
  color: #ef4444;
  font-size: 0.75rem;
}
</style>
