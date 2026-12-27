<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useNotificationStore } from '@/common/stores/notification'
import { isValidPersonName, normalizePersonName } from '@/common/utils/validation'
import BaseButton from '@/common/components/BaseButton.vue'
import FormControls from '@/common/components/FormControls.vue'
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

      <FormControls fill="light" typography="control">
        <form @submit.prevent="handleSave" class="profile-form">
          <v-row dense>
            <v-col cols="12" md="6">
              <label class="d-block ui-kit-fill-label mb-1">{{ t('auth.firstName') }}</label>
              <v-text-field
                v-model="firstName"
                maxlength="100"
                required
                :error="!!firstName && !isFirstNameValid"
                :error-messages="firstName && !isFirstNameValid ? [t('auth.nameInvalid')] : []"
                hide-details="auto"
              />
            </v-col>
            <v-col cols="12" md="6">
              <label class="d-block ui-kit-fill-label mb-1">{{ t('auth.lastName') }}</label>
              <v-text-field
                v-model="lastName"
                maxlength="100"
                required
                :error="!!lastName && !isLastNameValid"
                :error-messages="lastName && !isLastNameValid ? [t('auth.nameInvalid')] : []"
                hide-details="auto"
              />
            </v-col>
            <v-col cols="12" md="6">
              <label class="d-block ui-kit-fill-label mb-1">{{ t('auth.email') }}</label>
              <v-text-field :model-value="auth.user?.email || ''" type="email" disabled hide-details />
            </v-col>
          </v-row>
          <div class="pt-2">
            <BaseButton
              kind="primary"
              type="submit"
              :loading="isSaving"
              :disabled="!isChanged || !isValid || isSaving"
            >
              {{ t('common.save') }}
            </BaseButton>
          </div>
        </form>
      </FormControls>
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

        <BaseButton
          kind="semantic-filled"
          semantic="warning"
          prepend-icon="mdi-key-outline"
          @click="isChangePasswordDialogOpen = true"
        >
          {{ t('profile.changePasswordBtn') }}
        </BaseButton>
      </div>

      <v-divider class="my-4"></v-divider>

      <div class="d-flex align-center justify-space-between flex-wrap ga-4">
        <div>
          <div class="font-weight-bold text-body-1">{{ t('accountClosure.actionTitle') }}</div>
          <div class="text-caption text-medium-emphasis">{{ t('accountClosure.actionDesc') }}</div>
        </div>
        <BaseButton kind="semantic-filled" semantic="error" prepend-icon="mdi-account-remove-outline" @click="isAccountClosureOpen = true">
          {{ t('accountClosure.actionButton') }}
        </BaseButton>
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

        <BaseButton
          kind="semantic-filled"
          semantic="error"
          prepend-icon="mdi-logout"
          @click="auth.logout()"
        >
          {{ t('profile.logoutBtn') }}
        </BaseButton>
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

.profile-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  max-width: 680px;
}

.danger-zone-card {
  border-color: var(--semantic-danger-border);
}
</style>
