<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { useResendVerification } from '@/modules/auth/composables/useResendVerification'

const props = defineProps<{ email: string }>()
const emit = defineEmits<{ back: [] }>()

const { t } = useI18n()
const { isResending, cooldown: resendCooldown, resend } = useResendVerification()

function handleResendEmail() {
  resend(props.email.trim())
}
</script>

<template>
  <div class="auth-card-pending text-center">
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

    <button type="button" class="back-link" @click="emit('back')">{{ t('auth.backToLogin') }}</button>
  </div>
</template>

<style scoped>
.auth-card-pending {
  width: 100%;
  max-width: 440px;
  padding: 2.5rem;
  background: var(--ui-kit-surface);
  border: 1px solid var(--ui-kit-border);
  border-radius: 16px;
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

.text-h {
  color: var(--ui-kit-text-primary);
}

.back-link {
  display: inline-block;
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  font: inherit;
  color: var(--ui-kit-text-secondary);
  font-size: 0.9rem;
}

.back-link:hover {
  color: var(--ui-kit-text-primary);
}
</style>
