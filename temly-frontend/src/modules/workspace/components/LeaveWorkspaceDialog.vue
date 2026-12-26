<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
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
  uiKitDemo?: boolean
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
    <UiKitDialogFrame
      :ui-kit="uiKitDemo"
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
        <!-- Приоритетная безопасная Отмена -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn ui-kit-confirm-cancel ui-kit-secondary-action ui-kit-secondary-neutral"
          :disabled="leaveMutation.isPending.value"
          @click="close"
        >
          {{ t('settings.cancel') }}
        </v-btn>

        <!-- Кнопка подтверждения выхода -->
        <v-btn
          color="error"
          variant="flat"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg ui-kit-confirm-action ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-warning"
          :loading="leaveMutation.isPending.value"
          @click="leaveMutation.mutate()"
        >
          {{ t('settings.leaveConfirmBtn') }}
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

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
}
</style>
