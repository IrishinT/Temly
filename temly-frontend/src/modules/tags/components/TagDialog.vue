<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import FormControls from '@/common/components/FormControls.vue'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import type { PaletteColor } from '@/common/types/colors'
import type { TagResponse, CreateTagRequest } from '@/modules/tags/types'

const props = defineProps<{
  modelValue: boolean
  tag?: TagResponse | null
  loading?: boolean
  error?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: boolean): void
  (e: 'save', payload: CreateTagRequest): void
  (e: 'clear-error'): void
}>()

const { t } = useI18n()

const name = ref('')
const color = ref<PaletteColor>('COLOR_01')

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      emit('clear-error')
      if (props.tag) {
        name.value = props.tag.name
        color.value = props.tag.color
      } else {
        name.value = ''
        color.value = 'COLOR_01'
      }
    }
  }
)

function handleSave() {
  if (!name.value.trim()) return
  emit('save', {
    name: name.value.trim(),
    color: color.value
  })
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="440" @update:model-value="emit('update:modelValue', $event)">
    <DialogFrame variant="form" class="rounded-xl pa-2" header-class="pt-4 px-5 text-h6" content-class="px-5 pt-3 pb-5 d-flex flex-column ga-5" actions-class="px-5 pb-4 pt-0">
      <template #header>
        {{ tag ? t('tags.dialog.editTitle') : t('tags.dialog.newTitle') }}
      </template>

      <template #content>
        <FormControls>
          <div>
            <label class="form-field-label d-block mb-3">{{ t('tags.dialog.nameLabel') }}</label>
            <v-text-field v-model="name" class="form-field" density="compact" variant="outlined" :placeholder="t('tags.dialog.namePlaceholder')" maxlength="50" :error="!!error" :error-messages="error ? [error] : []" hide-details="auto" autofocus @update:model-value="emit('clear-error')" @keydown.enter="handleSave" />
          </div>
          <div>
            <label class="form-field-label d-block mb-3">{{ t('tags.dialog.colorLabel') }}</label>
            <ColorPickerPalette v-model="color" />
          </div>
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
