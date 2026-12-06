<script setup lang="ts">
import { computed, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { getApiErrorMessage } from '@/common/api/errors'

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
  <main class="d-flex align-center justify-center pa-6" style="min-height: 75vh">
    <v-card max-width="520" width="100%" class="pa-6">
      <template v-if="state === 'success'">
        <h1 class="text-h5 mb-3">{{ t('accountClosure.cancelledTitle') }}</h1>
        <p class="text-body-1">{{ t('accountClosure.cancelledDesc') }}</p>
        <p class="text-medium-emphasis">{{ t('accountClosure.redirectingToLogin') }}</p>
        <v-btn color="primary" to="/login">{{ t('accountClosure.backToLogin') }}</v-btn>
      </template>
      <template v-else>
        <h1 class="text-h5 mb-3">{{ t(state === 'error' ? 'accountClosure.cancelFailedTitle' : 'accountClosure.cancelTitle') }}</h1>
        <p v-if="!hasToken" class="text-body-1">{{ t('accountClosure.invalidLink') }}</p>
        <template v-else>
          <p class="text-body-1">{{ t('accountClosure.cancelDesc') }}</p>
          <v-alert v-if="error" type="error" variant="tonal" class="mb-4">{{ error }}</v-alert>
          <div class="d-flex ga-3 cancel-actions">
            <v-btn color="primary" class="cancel-action" :loading="state === 'loading'" @click="cancel">{{ t('accountClosure.cancelButton') }}</v-btn>
            <v-btn variant="text" class="login-action" to="/login">{{ t('accountClosure.backToLogin') }}</v-btn>
          </div>
        </template>
      </template>
    </v-card>
  </main>
</template>

<style scoped>
.cancel-actions {
  align-items: center;
}

.cancel-action {
  flex: 1 1 65%;
}

.login-action {
  flex: 0 1 35%;
}
</style>
