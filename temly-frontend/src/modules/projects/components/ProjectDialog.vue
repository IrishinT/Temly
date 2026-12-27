<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import FormControls from '@/common/components/FormControls.vue'
import type { ProjectResponse, UpdateProjectRequest } from '@/modules/projects/types'

const props = defineProps<{
  modelValue: boolean
  project: ProjectResponse | null
  loading?: boolean
  error?: string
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
    <DialogFrame variant="form" class="rounded-xl pa-2" header-class="pt-4 px-5 text-h6" content-class="px-5 pt-3 pb-5" actions-class="px-5 pb-4 pt-0">
      <template #header>
        {{ t('projects.dialog.editTitle') }}
      </template>

      <template #content>
        <FormControls>
          <label class="form-field-label d-block mb-3">{{ t('projects.dialog.nameLabel') }}</label>
          <v-text-field v-model="name" class="form-field" density="compact" variant="outlined" maxlength="100" :error="!!error" :error-messages="error ? [error] : []" hide-details="auto" autofocus @update:model-value="emit('clear-error')" @keydown.enter="handleSave" />
        </FormControls>
      </template>

      <template #actions>
        <DialogActions layout="form">
          <BaseButton kind="secondary" intent="cancel" :disabled="loading" @click="emit('update:modelValue', false)">{{ t('common.cancel') }}</BaseButton>
          <BaseButton kind="primary" intent="confirm" :loading="loading" :disabled="!name.trim()" @click="handleSave">{{ t('common.save') }}</BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>
