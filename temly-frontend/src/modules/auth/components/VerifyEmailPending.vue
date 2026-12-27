<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { useResendVerification } from '@/modules/auth/composables/useResendVerification'
import AuthStatusIcon from '@/common/components/AuthStatusIcon.vue'
import BaseButton from '@/common/components/BaseButton.vue'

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
    <AuthStatusIcon tone="info" icon="mdi-email-check-outline" />
    <h2 class="text-h5 font-weight-bold mb-2">{{ t('auth.verifyEmailTitle') }}</h2>
    <p class="text-medium-emphasis text-body-2 mb-4">
      {{ t('auth.verifyEmailDesc') }}<br />
      <strong class="text-h">{{ email }}</strong>
    </p>
    <p class="text-caption text-medium-emphasis mb-6">{{ t('auth.checkInbox') }}</p>

    <BaseButton kind="primary" block class="mb-3" :loading="isResending" :disabled="resendCooldown > 0" prepend-icon="mdi-email-sync-outline" @click="handleResendEmail">
      <span v-if="resendCooldown > 0">{{ t('auth.resendWait', { n: resendCooldown }) }}</span>
      <span v-else>{{ t('auth.resendBtn') }}</span>
    </BaseButton>

    <BaseButton kind="ghost" block @click="emit('back')">{{ t('auth.backToLogin') }}</BaseButton>
  </div>
</template>

<style scoped>
.auth-card-pending {
  width: 100%;
  max-width: 440px;
  padding: 2.5rem;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 16px;
}

.text-h {
  color: var(--text-primary);
}

</style>
