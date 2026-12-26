<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import type { WorkspaceMemberResponse } from '@/modules/workspace/types'

const { t } = useI18n()

const props = defineProps<{
  modelValue: boolean
  members?: WorkspaceMemberResponse[]
  transferOwnership?: (userId: number) => void
  uiKitDemo?: boolean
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
  enabled: computed(() => props.modelValue && props.members === undefined)
})

const eligibleMembers = computed(() => {
  return props.members ?? (members.value || []).filter((m) => m.userId !== authStore.user?.id)
})

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) selectedUserId.value = null
  }
)

const transferMutation = useMutation({
  mutationFn: async (userId: number) => {
    if (props.transferOwnership) props.transferOwnership(userId)
    else await api.post(`/members/${userId}/transfer-ownership`)
  },
  onSuccess: async () => {
    notify.success(t('settings.transferSuccess'))
    emit('update:modelValue', false)
    if (props.transferOwnership) return
    await workspaceStore.fetchWorkspaces()
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('settings.transferError'))
  }
})

function close() {
  emit('update:modelValue', false)
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="460" @update:model-value="emit('update:modelValue', $event)">
    <UiKitDialogFrame
      :ui-kit="uiKitDemo"
      variant="warning"
      class="bg-surface rounded-xl border pa-2"
      :style="uiKitDemo ? { '--ui-kit-field-fill': 'var(--ui-kit-field-fill-dark)' } : undefined"
      header-class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2"
      content-class="px-5 pt-2 pb-3"
      actions-class="px-5 pb-4 pt-2 d-flex ga-3"
    >
      <template #header>
        <v-icon icon="mdi-crown-outline" size="22" color="error" />
        {{ t('settings.transferDialogTitle') }}
      </template>

      <template #content>
        <p class="text-body-2 text-medium-emphasis mb-4">
          {{ t('settings.transferDialogDesc') }}
        </p>

        <div v-if="isLoading" class="d-flex align-center justify-center py-4">
          <v-progress-circular indeterminate size="24" color="primary" class="mr-2" />
          <span class="text-caption text-medium-emphasis">{{ t('settings.transferLoading') }}</span>
        </div>

        <div v-else-if="eligibleMembers.length === 0" class="text-caption text-error">
          {{ t('settings.transferNoMembers') }}
        </div>

        <div v-else>
          <label :class="['d-block mb-2', uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">
            {{ t('settings.transferEmailLabel') }}
          </label>
          <v-autocomplete
            v-model="selectedUserId"
            :items="eligibleMembers"
            item-title="email"
            item-value="userId"
            :placeholder="t('settings.transferEmailPlaceholder')"
            :no-data-text="t('settings.transferNotFound')"
            density="compact"
            variant="outlined"
            prepend-inner-icon="mdi-email-outline"
            hide-details
            clearable
            :class="uiKitDemo ? ['ui-kit-report-field', 'ui-kit-selection-field'] : 'member-select'"
            :menu-props="uiKitDemo ? { contentClass: 'ui-kit-selection-menu' } : undefined"
          />
        </div>
      </template>

      <template #actions>
        <!-- Безопасная заметная кнопка Отмена -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn ui-kit-confirm-cancel ui-kit-secondary-action ui-kit-secondary-neutral"
          :disabled="transferMutation.isPending.value"
          @click="close"
        >
          {{ t('settings.cancel') }}
        </v-btn>

        <!-- Кнопка передачи прав -->
        <v-btn
          color="error"
          variant="flat"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg ui-kit-confirm-action ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-warning"
          :loading="transferMutation.isPending.value"
          :disabled="!selectedUserId"
          @click="selectedUserId && transferMutation.mutate(selectedUserId)"
        >
          {{ t('settings.transferConfirmBtn') }}
        </v-btn>
      </template>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.member-select :deep(.v-field) {
  background-color: var(--ui-kit-background) !important;
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--ui-kit-text-primary);
}

.member-select :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
}
</style>
