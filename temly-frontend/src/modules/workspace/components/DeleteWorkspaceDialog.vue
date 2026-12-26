<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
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
  uiKitDemo?: boolean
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
    <UiKitDialogFrame
      :ui-kit="uiKitDemo"
      variant="danger"
      class="bg-surface rounded-xl border pa-2 danger-dialog"
      :style="uiKitDemo ? { '--ui-kit-field-fill': 'var(--ui-kit-field-fill-dark)' } : undefined"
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
          <label :class="['d-block mb-2', uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">
            {{ t('settings.deleteConfirmPrompt') }} <b class="text-h">{{ workspaceName }}</b>
          </label>
          <v-text-field
            v-if="uiKitDemo"
            v-model="confirmName"
            class="ui-kit-report-field"
            variant="outlined"
            density="compact"
            hide-details
            :placeholder="t('settings.deleteInputPlaceholder')"
            autofocus
          />
          <input
            v-else
            v-model="confirmName"
            type="text"
            class="custom-input w-100"
            :placeholder="t('settings.deleteInputPlaceholder')"
            autofocus
          />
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
        <!-- Безопасная, приоритетная кнопка Отмена -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn ui-kit-confirm-cancel ui-kit-secondary-action ui-kit-secondary-neutral"
          :disabled="deleteMutation.isPending.value"
          @click="close"
        >
          {{ t('settings.cancel') }}
        </v-btn>

        <!-- Опасная деструктивная кнопка -->
        <v-btn
          color="error"
          variant="flat"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg ui-kit-confirm-action ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-danger"
          :loading="deleteMutation.isPending.value"
          :disabled="!isDeleteAllowed"
          @click="deleteMutation.mutate()"
        >
          {{ t('settings.deleteConfirmBtn') }}
        </v-btn>
      </template>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.danger-dialog {
  border-color: rgba(239, 68, 68, 0.35) !important;
}

.text-h {
  color: var(--ui-kit-text-primary);
}

.custom-input {
  width: 100%;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--ui-kit-primary);
}

.confirm-block {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--ui-kit-border);
  transition: all 0.2s ease;
}

.confirm-block:hover {
  background: rgba(255, 255, 255, 0.05);
}

.confirm-block.is-checked {
  border-color: rgba(239, 68, 68, 0.5);
  background: rgba(239, 68, 68, 0.08);
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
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
