<script setup lang="ts">
import { useMutation } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'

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
    notify.success('Вы вышли из пространства')
    emit('update:modelValue', false)

    // Переключаемся на Personal-пространство
    const personal = workspaceStore.workspaces.find((w) => w.isPersonal)
    if (personal) {
      workspaceStore.setActiveWorkspace(personal.id)
    }
    window.location.href = '/'
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось покинуть пространство')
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
        Покинуть пространство?
      </v-card-title>

      <v-card-text class="px-5 pt-2 pb-3 text-body-2 text-medium-emphasis">
        Вы уверены, что хотите выйти из организации <b class="text-h">{{ workspaceName }}</b>? 
        Вы потеряете доступ к таймерам и проектам, а вернуться сможете только по повторному приглашению администратора.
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
          Отмена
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
          Покинуть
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