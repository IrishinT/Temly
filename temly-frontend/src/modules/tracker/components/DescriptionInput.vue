<script setup lang="ts">
import { ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    modelValue: string | null | undefined
    density?: 'compact' | 'comfortable' | 'default'
    placeholder?: string
  }>(),
  {
    modelValue: '',
    density: 'compact',
    placeholder: 'Над чем вы работаете?'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', value: string): void
  (e: 'save', value: string): void
}>()

const internalValue = ref(props.modelValue || '')

watch(
  () => props.modelValue,
  (newVal) => {
    internalValue.value = newVal || ''
  }
)

function onInput() {
  emit('update:modelValue', internalValue.value)
  emit('change', internalValue.value)
}

function onBlur() {
  emit('save', internalValue.value)
}

function onKeyDown(e: KeyboardEvent) {
  if (e.key === 'Enter') {
    ;(e.target as HTMLInputElement).blur() // Убирает фокус и вызывает onBlur (сохранение)
  }
}
</script>

<template>
  <v-text-field
    v-model="internalValue"
    :placeholder="placeholder"
    :density="density"
    variant="outlined"
    hide-details
    class="description-input-field"
    @input="onInput"
    @blur="onBlur"
    @keydown="onKeyDown"
  />
</template>

<style scoped>
.description-input-field :deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 8px;
  font-size: 0.95rem;
  color: var(--text-h);
  font-weight: 500;
}

.description-input-field :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.description-input-field :deep(.v-field:hover .v-field__outline) {
  --v-field-border-opacity: 0.5;
}

.description-input-field :deep(.v-field--focused .v-field__outline) {
  --v-field-border-opacity: 1;
}
</style>