<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import type { InvitationResponse, ReissueInvitationResponse } from '@/modules/workspace/types'
import InvitationLinkDialog from './InvitationLinkDialog.vue'

defineProps<{
  target: InvitationResponse | null
  loading: boolean
  result: ReissueInvitationResponse | null
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'confirm', id: number): void
}>()

const { t } = useI18n()
</script>

<template>
  <v-dialog :model-value="!!target && !result" max-width="480" @update:model-value="emit('close')">
    <DialogFrame variant="warning" class="bg-surface rounded-xl border pa-1">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
        {{ t('team.reissueTitle') }}
      </v-card-title>

      <v-card-text class="px-5 text-medium-emphasis">
        <i18n-t keypath="team.reissueDesc" tag="span">
          <template #email>
            <b class="text-h">{{ target?.email }}</b>
          </template>
        </i18n-t>
      </v-card-text>

      <DialogActions layout="confirmation" class="px-5 pb-5 pt-3">
        <BaseButton kind="secondary" intent="cancel" :disabled="loading" @click="emit('close')">
          {{ t('team.cancel') }}
        </BaseButton>
        <BaseButton
          kind="semantic-filled"
          semantic="warning"
          intent="confirm"
          :loading="loading"
          @click="target && emit('confirm', target.id)"
        >
          {{ t('team.reissueConfirmBtn') }}
        </BaseButton>
      </DialogActions>
    </DialogFrame>
  </v-dialog>
  <InvitationLinkDialog
    v-if="target && result"
    :model-value="true"
    :title="t('team.reissueSuccessTitle')"
    :invite-url="result.inviteUrl"
    :expires-at="result.expiresAt"
    @close="emit('close')"
  />
</template>

<style scoped>
.bg-surface {
  background: var(--surface) !important;
}
</style>
