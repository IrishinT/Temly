<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import DialogFrame from '@/common/components/DialogFrame.vue'
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = defineProps<{
  modelValue: boolean
  createWorkspace?: (name: string) => void
  uiKitDemo?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'created', workspaceId: number): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const workspaceName = ref('')
const isCreating = ref(false)
const errorMessage = ref('')

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      workspaceName.value = ''
      errorMessage.value = ''
    }
  }
)

function closeDialog() {
  emit('update:modelValue', false)
}

async function handleCreate() {
  const name = workspaceName.value.trim()
  if (!name) return

  isCreating.value = true
  errorMessage.value = ''

  try {
    if (props.createWorkspace) {
      props.createWorkspace(name)
      closeDialog()
      return
    }
    const newWs = await workspaceStore.createWorkspace(name)
    closeDialog()
    emit('created', newWs.id)
    window.location.reload()
  } catch (err: unknown) {
    errorMessage.value = getApiErrorMessage(err) || t('team.createError')
  } finally {
    isCreating.value = false
  }
}
</script>

<template>
  <v-dialog
    :model-value="modelValue"
    max-width="400"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <DialogFrame :ui-kit="props.uiKitDemo" variant="form" class="bg-surface rounded-xl border" :style="props.uiKitDemo ? { '--field-fill': 'var(--field-fill-dark)' } : undefined" header-class="pt-5 px-5 text-h6 font-weight-bold" content-class="px-5 pt-3 pb-2" :actions-class="`px-5 pb-5 pt-2 ${props.uiKitDemo ? 'ui-kit-balanced-form-actions' : ''}`">
      <template #header>
        {{ t('team.newWorkspaceTitle') }}
      </template>

      <template #content>
        <label :class="['d-block mb-1', props.uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">
          {{ t('team.workspaceNameLabel') }}
        </label>
        <v-text-field
          v-if="props.uiKitDemo"
          v-model="workspaceName"
          class="form-field"
          variant="outlined"
          density="compact"
          hide-details
          :placeholder="t('team.workspaceNamePlaceholder')"
          autofocus
          @input="errorMessage = ''"
          @keydown.enter="handleCreate"
        />
        <input
          v-else
          v-model="workspaceName"
          type="text"
          :placeholder="t('team.workspaceNamePlaceholder')"
          class="dialog-input"
          @input="errorMessage = ''"
          @keyup.enter="handleCreate"
          autofocus
        />
        <div v-if="errorMessage" class="text-error text-caption mt-1">{{ errorMessage }}</div>
      </template>

      <template #actions>
        <v-spacer v-if="!props.uiKitDemo"></v-spacer>
        <v-btn
          :variant="props.uiKitDemo ? 'outlined' : 'text'"
          :class="['text-none', props.uiKitDemo ? 'button--outlined dialog-action--cancel' : undefined]"
          :disabled="isCreating"
          @click="closeDialog"
        >
          {{ t('team.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          :class="['text-none', props.uiKitDemo ? 'button--primary-filled dialog-action--confirm' : 'font-weight-bold px-4 rounded-lg']"
          :loading="isCreating"
          :disabled="!workspaceName.trim()"
          @click="handleCreate"
        >
          {{ t('team.create') }}
        </v-btn>
      </template>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--surface) !important;
}

.dialog-input {
  width: 100%;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--background);
  color: var(--text-primary);
  outline: none;
  transition: border-color 0.2s;
  font-size: 0.95rem;
}

.dialog-input:focus {
  border-color: var(--primary);
}

.text-error {
  color: #ef4444 !important;
}
</style>
