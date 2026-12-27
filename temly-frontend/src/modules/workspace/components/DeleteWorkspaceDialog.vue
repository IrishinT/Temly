<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import FormControls from '@/common/components/FormControls.vue'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMutation } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'

const { t } = useI18n()

const props = defineProps<{
  modelValue: boolean
  workspaceName?: string
  deleteWorkspace?: () => void
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const confirmName = ref('')
const isConfirmed = ref(false)

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      confirmName.value = ''
      isConfirmed.value = false
    }
  }
)

const isNameMatched = computed(() => {
  return confirmName.value.trim() === (props.workspaceName || '').trim()
})

const isDeleteAllowed = computed(() => isNameMatched.value && isConfirmed.value)

const deleteMutation = useMutation({
  mutationFn: async () => {
    if (props.deleteWorkspace) props.deleteWorkspace()
    else await api.delete(`/workspaces/${workspaceStore.activeWorkspaceId}`)
  },
  onSuccess: async () => {
    notify.success(t('settings.deleteSuccess'))
    emit('update:modelValue', false)
    if (props.deleteWorkspace) return

    const personal = workspaceStore.workspaces.find((w) => w.isPersonal)
    if (personal) {
      workspaceStore.setActiveWorkspace(personal.id)
    }
    window.location.href = '/'
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('settings.deleteError'))
  }
})

function close() {
  emit('update:modelValue', false)
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="480" @update:model-value="emit('update:modelValue', $event)">
    <DialogFrame
      variant="danger"
      class="bg-surface rounded-xl border pa-2 danger-dialog"
      header-class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2"
      content-class="px-5 pt-2 pb-3 d-flex flex-column ga-4"
      actions-class="px-5 pb-4 pt-2 d-flex ga-3"
    >
      <template #header>
        <v-icon icon="mdi-alert-octagon" size="24" color="error" />
        {{ t('settings.deleteDialogTitle') }}
      </template>

      <template #content>
        <p class="text-body-2 text-medium-emphasis mb-0">
          {{ t('settings.deleteDialogDesc') }}
        </p>

        <div>
          <label class="d-block mb-2 ui-kit-fill-label">
            {{ t('settings.deleteConfirmPrompt') }} <b class="text-h">{{ workspaceName }}</b>
          </label>
          <FormControls fill="dark" typography="control">
            <v-text-field v-model="confirmName" hide-details :placeholder="t('settings.deleteInputPlaceholder')" autofocus />
          </FormControls>
        </div>

        <!-- Аккуратный блок подтверждения последствий -->
        <div
          class="confirm-block d-flex align-center ga-3 pa-3 rounded-lg cursor-pointer"
          :class="{ 'is-checked': isConfirmed }"
          @click="isConfirmed = !isConfirmed"
        >
          <v-checkbox-btn
            v-model="isConfirmed"
            color="error"
            density="compact"
            class="flex-shrink-0"
            @click.stop
          />
          <span class="text-caption text-medium-emphasis user-select-none line-height-sm">
            {{ t('settings.deleteCheckbox') }}
          </span>
        </div>
      </template>

      <template #actions>
        <DialogActions layout="confirmation">
        <!-- Безопасная, приоритетная кнопка Отмена -->
        <BaseButton
          kind="secondary"
          intent="cancel"
          :disabled="deleteMutation.isPending.value"
          @click="close"
        >
          {{ t('settings.cancel') }}
        </BaseButton>

        <!-- Опасная деструктивная кнопка -->
        <BaseButton
          kind="semantic-filled"
          semantic="error"
          intent="confirm"
          :loading="deleteMutation.isPending.value"
          :disabled="!isDeleteAllowed"
          @click="deleteMutation.mutate()"
        >
          {{ t('settings.deleteConfirmBtn') }}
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

.danger-dialog {
  border-color: rgba(239, 68, 68, 0.35) !important;
}

.text-h {
  color: var(--text-primary);
}

.confirm-block {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--border);
  transition: all 0.2s ease;
}

.confirm-block:hover {
  background: rgba(255, 255, 255, 0.05);
}

.confirm-block.is-checked {
  border-color: var(--semantic-danger);
  background: color-mix(in srgb, var(--semantic-danger) 10%, transparent);
}

.user-select-none {
  user-select: none;
}

.line-height-sm {
  line-height: 1.35;
}

.cursor-pointer {
  cursor: pointer;
}
</style>
