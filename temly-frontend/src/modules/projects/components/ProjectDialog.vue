<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import type { ProjectResponse, UpdateProjectRequest } from '@/modules/projects/types'

const props = defineProps<{
  modelValue: boolean
  project: ProjectResponse | null
  loading?: boolean
  error?: string
  uiKitDemo?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: boolean): void
  (e: 'save', payload: UpdateProjectRequest): void
  (e: 'clear-error'): void
}>()

const { t } = useI18n()
const name = ref('')

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      emit('clear-error')
      name.value = props.project ? props.project.name : ''
    }
  }
)

function handleSave() {
  if (!name.value.trim() || !props.project) return
  emit('save', {
    name: name.value.trim(),
    clientId: props.project.clientId
  })
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="480" @update:model-value="emit('update:modelValue', $event)">
    <UiKitDialogFrame :ui-kit="uiKitDemo" variant="form" class="bg-surface border rounded-xl pa-2" :style="uiKitDemo ? { '--ui-kit-field-fill': 'var(--ui-kit-field-fill-dark)' } : undefined" :header-class="uiKitDemo ? 'pt-4 px-5 text-h6' : 'pt-4 px-5 text-h6 font-weight-bold'" content-class="px-5 pt-3 pb-5" :actions-class="`px-5 pb-4 pt-0 d-flex ga-3 ${uiKitDemo ? 'ui-kit-balanced-form-actions' : 'justify-end'}`">
      <template #header>
        {{ t('projects.dialog.editTitle') }}
      </template>

      <template #content>
        <label :class="['d-block mb-3', uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">{{ t('projects.dialog.nameLabel') }}</label>
        <v-text-field v-if="uiKitDemo" v-model="name" class="ui-kit-report-field" density="compact" variant="outlined" hide-details @input="emit('clear-error')" @keydown.enter="handleSave" />
        <input v-else
          v-model="name"
          type="text"
          class="custom-input"
          autofocus
          @input="emit('clear-error')"
          @keydown.enter="handleSave"
        />
        <div v-if="error" class="text-error text-caption mt-1">{{ error }}</div>
      </template>

      <template #actions>
        <v-btn :variant="uiKitDemo ? 'tonal' : 'text'" :class="['text-none px-4', uiKitDemo ? 'ui-kit-secondary-action ui-kit-secondary-neutral ui-kit-confirm-cancel' : 'font-weight-medium']" :disabled="loading" @click="emit('update:modelValue', false)">
          {{ t('common.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          :class="['text-none', uiKitDemo ? 'ui-kit-primary-action ui-kit-confirm-action' : 'font-weight-bold px-6 rounded-lg']"
          :loading="loading"
          :disabled="!name.trim()"
          @click="handleSave"
        >
          {{ t('common.save') }}
        </v-btn>
      </template>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.custom-input {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  font-size: 0.95rem;
}
.custom-input:focus { border-color: var(--ui-kit-primary); }
.text-error { color: #ef4444 !important; }
</style>
