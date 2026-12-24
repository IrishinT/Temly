<script setup lang="ts">
import { useI18n } from 'vue-i18n'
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
    <v-card class="bg-surface rounded-xl border pa-1 ui-kit-confirmation-dialog ui-kit-confirmation-danger">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold ui-kit-confirmation-title">
        {{ t('team.removeMemberTitle') }}
      </v-card-title>
      <v-card-text class="px-5 text-medium-emphasis">
        <i18n-t keypath="team.removeMemberDesc" tag="span">
          <template #email>
            <b class="text-h">{{ target?.email }}</b>
          </template>
        </i18n-t>
      </v-card-text>
      <v-card-actions class="px-5 pb-5 pt-3">
        <v-spacer></v-spacer>
        <v-btn variant="text" class="text-none ui-kit-confirm-cancel ui-kit-secondary-action ui-kit-secondary-neutral" :disabled="loading" @click="emit('close')">
          {{ t('team.cancel') }}
        </v-btn>
        <v-btn
          color="error"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg ui-kit-confirm-action ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-danger"
          :loading="loading"
          @click="target && emit('confirm', target.userId)"
        >
          {{ t('team.removeBtn') }}
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}
.text-h {
  color: var(--text-h);
}
</style>
