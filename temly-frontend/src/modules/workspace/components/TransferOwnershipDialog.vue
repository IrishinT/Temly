<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import FormControls from '@/common/components/FormControls.vue'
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
    <DialogFrame
      variant="warning"
      class="bg-surface rounded-xl border pa-2"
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
          <label class="d-block mb-2 ui-kit-fill-label">
            {{ t('settings.transferEmailLabel') }}
          </label>
          <FormControls fill="dark" typography="control" menu-typography="menu">
            <v-autocomplete
              v-model="selectedUserId"
              :items="eligibleMembers"
              item-title="email"
              item-value="userId"
              :placeholder="t('settings.transferEmailPlaceholder')"
              :no-data-text="t('settings.transferNotFound')"
              prepend-inner-icon="mdi-email-outline"
              hide-details
              clearable
            />
          </FormControls>
        </div>
      </template>

      <template #actions>
        <DialogActions layout="confirmation">
        <!-- Безопасная заметная кнопка Отмена -->
        <BaseButton
          kind="secondary"
          intent="cancel"
          :disabled="transferMutation.isPending.value"
          @click="close"
        >
          {{ t('settings.cancel') }}
        </BaseButton>

        <!-- Кнопка передачи прав -->
        <BaseButton
          kind="semantic-filled"
          semantic="warning"
          intent="confirm"
          :loading="transferMutation.isPending.value"
          :disabled="!selectedUserId"
          @click="selectedUserId && transferMutation.mutate(selectedUserId)"
        >
          {{ t('settings.transferConfirmBtn') }}
        </BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>
