<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'

defineProps<{
  target: WorkspaceMemberResponse | null
  loading: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'confirm', userId: number): void
}>()

const { t } = useI18n()
</script>

<template>
  <v-dialog :model-value="!!target" max-width="420" @update:model-value="emit('close')">
    <DialogFrame
      variant="danger"
      class="bg-surface rounded-xl border pa-1"
      header-class="pt-5 px-5 text-h6 font-weight-bold"
      content-class="px-5 text-medium-emphasis"
      actions-class="px-5 pb-5 pt-3"
    >
      <template #header>
        {{ t('team.removeMemberTitle') }}
      </template>
      <template #content>
        <i18n-t keypath="team.removeMemberDesc" tag="span">
          <template #email>
            <b class="text-h">{{ target?.email }}</b>
          </template>
        </i18n-t>
      </template>
      <template #actions>
        <DialogActions layout="confirmation">
        <BaseButton kind="secondary" intent="cancel" :disabled="loading" @click="emit('close')">
          {{ t('team.cancel') }}
        </BaseButton>
        <BaseButton
          kind="semantic-filled"
          semantic="error"
          intent="confirm"
          :loading="loading"
          @click="target && emit('confirm', target.userId)"
        >
          {{ t('team.removeBtn') }}
        </BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.text-h {
  color: var(--text-primary);
}
</style>
