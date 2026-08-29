<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()
const notify = useNotificationStore()

const selectedUserId = ref<number | null>(null)

const { data: members, isLoading } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: computed(() => props.modelValue)
})

const eligibleMembers = computed(() => {
  return (members.value || []).filter((m) => m.userId !== authStore.user?.id)
})

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) selectedUserId.value = null
  }
)

const transferMutation = useMutation({
  mutationFn: (userId: number) => api.post(`/members/${userId}/transfer-ownership`),
  onSuccess: async () => {
    notify.success('Права владельца успешно переданы')
    emit('update:modelValue', false)
    await workspaceStore.fetchWorkspaces()
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось передать права владения')
  }
})

function close() {
  emit('update:modelValue', false)
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="460" @update:model-value="emit('update:modelValue', $event)">
    <v-card class="bg-surface rounded-xl border pa-2">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2">
        <v-icon icon="mdi-crown-outline" size="22" color="error" />
        Передать права владения
      </v-card-title>

      <v-card-text class="px-5 pt-2 pb-3">
        <p class="text-body-2 text-medium-emphasis mb-4">
          Выберите участника, которому перейдут права главного владельца пространства. Ваша роль будет изменена на <b>ADMIN</b>.
        </p>

        <div v-if="isLoading" class="d-flex align-center justify-center py-4">
          <v-progress-circular indeterminate size="24" color="primary" class="mr-2" />
          <span class="text-caption text-medium-emphasis">Загрузка участников...</span>
        </div>

        <div v-else-if="eligibleMembers.length === 0" class="text-caption text-error">
          В пространстве нет других участников для передачи прав.
        </div>

        <div v-else>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            Email нового владельца
          </label>
          <v-autocomplete
            v-model="selectedUserId"
            :items="eligibleMembers"
            item-title="email"
            item-value="userId"
            placeholder="Введите email участника..."
            no-data-text="Участник не найден"
            density="compact"
            variant="outlined"
            prepend-inner-icon="mdi-email-outline"
            hide-details
            clearable
            class="member-select"
          />
        </div>
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-2 d-flex ga-3">
        <!-- Безопасная заметная кнопка Отмена -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
          :disabled="transferMutation.isPending.value"
          @click="close"
        >
          Отмена
        </v-btn>

        <!-- Кнопка передачи прав -->
        <v-btn
          color="error"
          variant="flat"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg"
          :loading="transferMutation.isPending.value"
          :disabled="!selectedUserId"
          @click="selectedUserId && transferMutation.mutate(selectedUserId)"
        >
          Передать
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}

.member-select :deep(.v-field) {
  background-color: var(--bg) !important;
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--text-h);
}

.member-select :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--text-h) !important;
}
</style>