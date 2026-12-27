<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { getApiErrorMessage } from '@/common/api/errors'
import AuthStatusIcon from '@/common/components/AuthStatusIcon.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const token = typeof route.query.token === 'string' ? route.query.token : ''
const state = ref<'ready' | 'loading' | 'success' | 'error'>('ready')
const error = ref('')
let redirectTimer: ReturnType<typeof setTimeout> | null = null
const hasToken = computed(() => /^[a-f0-9]{64}$/.test(token))

onUnmounted(() => {
  if (redirectTimer) clearTimeout(redirectTimer)
})

async function cancel() {
  if (!hasToken.value || state.value === 'loading') return
  state.value = 'loading'
  error.value = ''
  try {
    await api.post('/auth/closure/cancel', { token })
    state.value = 'success'
    await router.replace({ path: '/cancel-account-closure', query: {} })
    redirectTimer = setTimeout(() => router.replace('/login'), 1800)
  } catch (e) {
    state.value = 'error'
    error.value = getApiErrorMessage(e) || t('accountClosure.cancelError')
    await router.replace({ path: '/cancel-account-closure', query: {} })
  }
}
</script>

<template>
  <main class="cancel-closure-page d-flex align-center justify-center pa-6">
    <v-card max-width="520" width="100%" class="cancel-closure-card bg-surface border text-center">
      <template v-if="state === 'success'">
        <AuthStatusIcon tone="success" icon="mdi-check-decagram-outline" />
        <h1 class="text-h5 font-weight-bold mb-2">{{ t('accountClosure.cancelledTitle') }}</h1>
        <p class="text-body-2 text-medium-emphasis mb-2">{{ t('accountClosure.cancelledDesc') }}</p>
        <p class="text-body-2 text-medium-emphasis mb-5">{{ t('accountClosure.redirectingToLogin') }}</p>
        <BaseButton kind="primary" block to="/login">{{ t('accountClosure.backToLogin') }}</BaseButton>
      </template>
      <template v-else-if="!hasToken">
        <AuthStatusIcon tone="warning" icon="mdi-link-variant-off" />
        <h1 class="text-h5 font-weight-bold mb-2">{{ t('accountClosure.cancelInvalidTitle') }}</h1>
        <p class="text-body-2 text-medium-emphasis mb-5">{{ t('accountClosure.invalidLink') }}</p>
        <BaseButton kind="primary" block to="/login">{{ t('accountClosure.backToLogin') }}</BaseButton>
      </template>
      <template v-else>
        <template v-if="state === 'loading'">
          <LoadingIndicator :size="32" class="mb-4" />
          <h1 class="text-h5 font-weight-bold mb-2">{{ t('accountClosure.cancelTitle') }}</h1>
          <p class="text-body-2 text-medium-emphasis mb-5">{{ t('accountClosure.cancelDesc') }}</p>
        </template>
        <template v-else-if="state === 'error'">
          <AuthStatusIcon tone="error" icon="mdi-alert-circle-outline" />
          <h1 class="text-h5 font-weight-bold mb-2">{{ t('accountClosure.cancelFailedTitle') }}</h1>
          <p class="text-body-2 text-medium-emphasis mb-5">{{ error }}</p>
        </template>
        <template v-else>
          <AuthStatusIcon tone="warning" icon="mdi-delete-clock-outline" />
          <h1 class="text-h5 font-weight-bold mb-2">{{ t('accountClosure.cancelTitle') }}</h1>
          <p class="text-body-2 text-medium-emphasis mb-5">{{ t('accountClosure.cancelDesc') }}</p>
        </template>
        <DialogActions layout="form">
          <template #cancel><BaseButton kind="secondary" intent="cancel" to="/login">{{ t('accountClosure.backToLogin') }}</BaseButton></template>
          <BaseButton kind="primary" intent="confirm" :loading="state === 'loading'" @click="cancel">{{ state === 'error' ? t('common.retry') : t('accountClosure.cancelButton') }}</BaseButton>
        </DialogActions>
      </template>
    </v-card>
  </main>
</template>

<style scoped>
.cancel-closure-page {
  min-height: 75vh;
}

.cancel-closure-card {
  padding: var(--space-6);
  border-radius: var(--auth-card-radius);
}
</style>
