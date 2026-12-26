<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import type { PaletteColor } from '@/common/types/colors'
import type { TagResponse, CreateTagRequest } from '@/modules/tags/types'

const props = defineProps<{
  modelValue: boolean
  tag?: TagResponse | null
  loading?: boolean
  error?: string
  uiKitDemo?: boolean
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
    <UiKitDialogFrame :ui-kit="uiKitDemo" variant="form" class="bg-surface border rounded-xl pa-2" :style="uiKitDemo ? { '--ui-kit-field-fill': 'var(--ui-kit-field-fill-dark)' } : undefined" :header-class="uiKitDemo ? 'pt-4 px-5 text-h6' : 'pt-4 px-5 text-h6 font-weight-bold'" content-class="px-5 pt-3 pb-5 d-flex flex-column ga-5" :actions-class="`px-5 pb-4 pt-0 d-flex ga-3 ${uiKitDemo ? 'ui-kit-balanced-form-actions' : 'justify-end'}`">
      <template #header>
        {{ tag ? t('tags.dialog.editTitle') : t('tags.dialog.newTitle') }}
      </template>

      <template #content>
        <div>
          <label :class="['d-block mb-3', uiKitDemo ? 'ui-kit-fill-label' : 'text-caption text-medium-emphasis font-weight-medium']">{{ t('tags.dialog.nameLabel') }}</label>
          <v-text-field v-if="uiKitDemo" v-model="name" class="ui-kit-report-field" density="compact" variant="outlined" :placeholder="t('tags.dialog.namePlaceholder')" hide-details @input="emit('clear-error')" @keydown.enter="handleSave" />
          <input v-else
            v-model="name"
            type="text"
            :placeholder="t('tags.dialog.namePlaceholder')"
            class="custom-input"
            autofocus
            @input="emit('clear-error')"
            @keydown.enter="handleSave"
          />
          <div v-if="error" class="text-error text-caption mt-1">{{ error }}</div>
        </div>

        <div>
          <label class="d-block text-caption text-medium-emphasis mb-3 font-weight-medium">{{ t('tags.dialog.colorLabel') }}</label>
          <ColorPickerPalette v-model="color" />
        </div>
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
