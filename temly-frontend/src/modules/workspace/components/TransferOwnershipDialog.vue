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

// Загружаем список участников только при открытом диалоге
const { data: members, isLoading } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: computed(() => props.modelValue)
})

// Исключаем текущего владельца из списка кандидатов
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
</script>

<template>
  <v-dialog
    :model-value="modelValue"
    max-width="460"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <v-card class="bg-surface rounded-xl border pa-1">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2">
        <v-icon icon="mdi-crown-outline" size="22" color="error" />
        Передать права владения
      </v-card-title>

      <v-card-text class="px-5 text-medium-emphasis">
        <p class="mb-4">
          Выберите участника, которому перейдут права главного владельца пространства. Ваша роль будет изменена на <b>ADMIN</b>.
        </p>

        <div v-if="isLoading" class="d-flex align-center justify-center py-4">
          <v-progress-circular indeterminate size="24" color="primary" class="mr-2" />
          <span>Загрузка участников...</span>
        </div>

        <div v-else-if="eligibleMembers.length === 0" class="text-caption text-error">
          В пространстве нет других участников для передачи прав.
        </div>

        <div v-else>
          <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
            Email нового владельца
          </label>
          <v-autocomplete
            v-model="selectedUserId"
            :items="eligibleMembers"
            item-title="email"
            item-value="userId"
            placeholder="Введите email участника..."
            no-data-text="Участник с таким email не найден"
            density="compact"
            variant="outlined"
            prepend-inner-icon="mdi-email-outline"
            hide-details
            clearable
            class="member-autocomplete"
          />
        </div>
      </v-card-text>

      <v-card-actions class="px-5 pb-5 pt-3">
        <v-spacer></v-spacer>
        <v-btn
          variant="text"
          class="text-none"
          :disabled="transferMutation.isPending.value"
          @click="emit('update:modelValue', false)"
        >
          Отмена
        </v-btn>
        <v-btn
          color="error"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg"
          :loading="transferMutation.isPending.value"
          :disabled="!selectedUserId"
          @click="selectedUserId && transferMutation.mutate(selectedUserId)"
        >
          Передать владение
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
</style>