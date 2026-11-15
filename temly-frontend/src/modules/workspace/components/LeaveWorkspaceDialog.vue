<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { useMutation } from '@tanstack/vue-query'
import { useI18n } from 'vue-i18n'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'

const { t } = useI18n()

defineProps<{
  modelValue: boolean
  workspaceName?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const leaveMutation = useMutation({
  mutationFn: () => api.delete(`/members/${authStore.user?.id}`),
  onSuccess: async () => {
    notify.success(t('settings.leaveSuccess'))
    emit('update:modelValue', false)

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
    <v-card class="bg-surface rounded-xl border pa-2">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2">
        <v-icon icon="mdi-exit-to-app" size="24" color="error" />
        {{ t('settings.leaveDialogTitle') }}
      </v-card-title>

      <v-card-text class="px-5 pt-2 pb-3 text-body-2 text-medium-emphasis">
        {{ t('settings.leaveDialogDesc', { name: workspaceName }) }}
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-2 d-flex ga-3">
        <!-- Приоритетная безопасная Отмена -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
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
          class="text-none font-weight-bold flex-1-1 rounded-lg"
          :loading="leaveMutation.isPending.value"
          @click="leaveMutation.mutate()"
        >
          {{ t('settings.leaveConfirmBtn') }}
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

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--text-h) !important;
}
</style>
