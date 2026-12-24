<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = defineProps<{
  modelValue: boolean
  createWorkspace?: (name: string) => void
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
    <v-card class="bg-surface rounded-xl border">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
        {{ t('team.newWorkspaceTitle') }}
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-2">
        <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
          {{ t('team.workspaceNameLabel') }}
        </label>
        <input
          v-model="workspaceName"
          type="text"
          :placeholder="t('team.workspaceNamePlaceholder')"
          class="dialog-input"
          @input="errorMessage = ''"
          @keyup.enter="handleCreate"
          autofocus
        />
        <div v-if="errorMessage" class="text-error text-caption mt-1">{{ errorMessage }}</div>
      </v-card-text>

      <v-card-actions class="px-5 pb-5 pt-2">
        <v-spacer></v-spacer>
        <v-btn
          variant="text"
          class="text-none"
          :disabled="isCreating"
          @click="closeDialog"
        >
          {{ t('team.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          class="text-none font-weight-bold px-4 rounded-lg"
          :loading="isCreating"
          :disabled="!workspaceName.trim()"
          @click="handleCreate"
        >
          {{ t('team.create') }}
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}

.dialog-input {
  width: 100%;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  transition: border-color 0.2s;
  font-size: 0.95rem;
}

.dialog-input:focus {
  border-color: var(--accent);
}

.text-error {
  color: #ef4444 !important;
}
</style>
