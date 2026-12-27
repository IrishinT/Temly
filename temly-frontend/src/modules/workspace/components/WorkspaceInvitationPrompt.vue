<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'

defineProps<{
  state: 'loading' | 'ready' | 'mismatch' | 'error'
  workspaceName?: string
  inviterName?: string
  emailMasked?: string
  accountEmail?: string
  errorMessage?: string
  actionError?: string
  loading?: boolean
}>()

const emit = defineEmits<{
  accept: []
  decline: []
  switchAccount: []
  close: []
}>()

const { t } = useI18n()
</script>

<template>
  <v-card class="workspace-invitation-prompt bg-surface rounded-xl border pa-2" elevation="0">
    <div v-if="state === 'loading'" class="pa-8 text-center">
      <LoadingIndicator>{{ t('invite.loading') }}</LoadingIndicator>
    </div>
    <template v-else-if="state === 'ready'">
      <v-card-text class="px-6 pt-6 pb-0">
        <div class="d-flex align-center ga-3 mb-5">
          <div class="icon-badge"><v-icon icon="mdi-account-plus-outline" size="22" color="primary" /></div>
          <h2 class="text-h6 font-weight-bold text-h">{{ t('invite.modalTitle') }}</h2>
        </div>
        <div class="mb-5">
          <div class="text-caption text-medium-emphasis mb-1">{{ t('invite.workspaceLabel') }}</div>
          <div class="workspace-name">{{ workspaceName }}</div>
        </div>
        <p class="text-body-1 text-medium-emphasis mb-0">
          <i18n-t keypath="invite.invitedByText" tag="span">
            <template #inviter><strong class="text-h">{{ inviterName }}</strong></template>
          </i18n-t>
        </p>
        <v-alert v-if="actionError" type="error" variant="tonal" density="compact" class="text-caption mt-4">{{ actionError }}</v-alert>
      </v-card-text>
      <v-card-actions class="px-6 pb-6 pt-6">
        <DialogActions layout="form">
          <template #cancel><BaseButton kind="outlined" intent="cancel" :disabled="loading" @click="emit('decline')">{{ t('invite.declineBtn') }}</BaseButton></template>
          <template #confirm><BaseButton kind="primary" intent="confirm" :loading="loading" @click="emit('accept')">{{ t('invite.acceptBtn') }}</BaseButton></template>
        </DialogActions>
      </v-card-actions>
    </template>
    <template v-else-if="state === 'mismatch'">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-3">
        <v-icon icon="mdi-account-switch-outline" color="semantic-warning" size="22" />{{ t('invite.mismatchTitle') }}
      </v-card-title>
      <v-card-text class="px-5 pt-3 pb-4 text-body-1 text-medium-emphasis">
        <i18n-t keypath="invite.mismatchDesc" tag="span">
          <template #currentEmail><strong class="text-h">{{ accountEmail }}</strong></template>
          <template #invitedEmail><strong class="text-h">{{ emailMasked }}</strong></template>
        </i18n-t>
      </v-card-text>
      <v-card-actions class="px-5 pb-5 pt-1">
        <DialogActions layout="form">
          <template #cancel><BaseButton kind="secondary" intent="cancel" @click="emit('close')">{{ t('invite.notNowBtn') }}</BaseButton></template>
          <template #confirm><BaseButton kind="semantic-filled" semantic="warning" intent="confirm" @click="emit('switchAccount')">{{ t('invite.switchAccountBtn') }}</BaseButton></template>
        </DialogActions>
      </v-card-actions>
    </template>
    <template v-else>
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-3">
        <v-icon icon="mdi-link-off" color="semantic-danger" size="22" />{{ t('invite.invalidLinkTitle') }}
      </v-card-title>
      <v-card-text class="px-5 pt-3 pb-4 text-body-1 text-medium-emphasis">{{ errorMessage }}</v-card-text>
      <v-card-actions class="px-5 pb-5 pt-1"><BaseButton kind="secondary" block @click="emit('close')">{{ t('common.close') }}</BaseButton></v-card-actions>
    </template>
  </v-card>
</template>

<style scoped>
.workspace-invitation-prompt { width: 100%; max-width: var(--workspace-invitation-width); }
.text-h { color: var(--text-primary); }
.workspace-name { font-size: 1.75rem; font-weight: 700; line-height: 1.2; color: var(--text-primary); }
.icon-badge { display: grid; width: 40px; height: 40px; flex-shrink: 0; place-items: center; border-radius: var(--radius-control); background: var(--selection-bg); }
</style>
