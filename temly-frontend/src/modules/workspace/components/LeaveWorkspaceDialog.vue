<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import { useMutation } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'

const { t } = useI18n()

const props = defineProps<{
  modelValue: boolean
  workspaceName?: string
  leaveWorkspace?: () => void
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const leaveMutation = useMutation({
  mutationFn: async () => {
    if (props.leaveWorkspace) props.leaveWorkspace()
    else await api.delete(`/members/${authStore.user?.id}`)
  },
  onSuccess: async () => {
    notify.success(t('settings.leaveSuccess'))
    emit('update:modelValue', false)
    if (props.leaveWorkspace) return

    // Переключаемся на Personal-пространство
    const personal = workspaceStore.workspaces.find((w) => w.isPersonal)
    if (personal) {
      workspaceStore.setActiveWorkspace(personal.id)
    }
    window.location.href = '/'
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('settings.leaveError'))
  }
})

function close() {
  emit('update:modelValue', false)
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="440" @update:model-value="emit('update:modelValue', $event)">
    <DialogFrame
      variant="warning"
      class="bg-surface rounded-xl border pa-2"
      header-class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2"
      content-class="px-5 pt-2 pb-3 text-body-2 text-medium-emphasis"
      actions-class="px-5 pb-4 pt-2 d-flex ga-3"
    >
      <template #header>
        <v-icon icon="mdi-exit-to-app" size="24" color="error" />
        {{ t('settings.leaveDialogTitle') }}
      </template>

      <template #content>
        {{ t('settings.leaveDialogDesc', { name: workspaceName }) }}
      </template>

      <template #actions>
        <DialogActions layout="confirmation">
        <!-- Приоритетная безопасная Отмена -->
        <BaseButton
          kind="secondary"
          intent="cancel"
          :disabled="leaveMutation.isPending.value"
          @click="close"
        >
          {{ t('settings.cancel') }}
        </BaseButton>

        <!-- Кнопка подтверждения выхода -->
        <BaseButton
          kind="semantic-filled"
          semantic="warning"
          intent="confirm"
          :loading="leaveMutation.isPending.value"
          @click="leaveMutation.mutate()"
        >
          {{ t('settings.leaveConfirmBtn') }}
        </BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--surface) !important;
}

.text-h {
  color: var(--text-primary);
}

</style>
