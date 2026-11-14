<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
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
    <v-card class="bg-surface border rounded-xl pa-2">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold">
        {{ tag ? t('tags.dialog.editTitle') : t('tags.dialog.newTitle') }}
      </v-card-title>

      <v-card-text class="px-5 pt-3 pb-5 d-flex flex-column ga-5">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">{{ t('tags.dialog.nameLabel') }}</label>
          <input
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
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-0 d-flex justify-end ga-3">
        <v-btn variant="text" class="text-none font-weight-medium px-4" :disabled="loading" @click="emit('update:modelValue', false)">
          {{ t('common.cancel') }}
        </v-btn>
        <v-btn
          color="primary"
          variant="flat"
          class="text-none font-weight-bold px-6 rounded-lg"
          :loading="loading"
          :disabled="!name.trim()"
          @click="handleSave"
        >
          {{ t('common.save') }}
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.custom-input {
  width: 100%;
  padding: 0.75rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}
.custom-input:focus { border-color: var(--accent); }
.text-error { color: #ef4444 !important; }
</style>
