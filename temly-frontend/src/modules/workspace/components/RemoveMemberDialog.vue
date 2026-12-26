<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'

defineProps<{
  target: WorkspaceMemberResponse | null
  loading: boolean
  uiKitDemo?: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'confirm', userId: number): void
}>()

const { t } = useI18n()
</script>

<template>
  <v-dialog :model-value="!!target" max-width="420" @update:model-value="emit('close')">
    <UiKitDialogFrame
      :ui-kit="uiKitDemo"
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
      </template>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}
.text-h {
  color: var(--ui-kit-text-primary);
}
</style>
