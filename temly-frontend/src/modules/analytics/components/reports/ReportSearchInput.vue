<script setup lang="ts">
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useDebounceFn } from '@vueuse/core'

const props = withDefaults(
  defineProps<{
    modelValue?: string
    placeholder?: string
    uiKitDemo?: boolean
  }>(),
  {
    modelValue: '',
    placeholder: '',
    uiKitDemo: false
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
}>()

const { t } = useI18n()
const internalValue = ref(props.modelValue)

const updateModel = useDebounceFn((val: string) => {
  emit('update:modelValue', val || '')
}, 400)

watch(internalValue, (newVal) => {
  updateModel(newVal)
})

watch(
  () => props.modelValue,
  (newVal) => {
    if (newVal !== internalValue.value) {
      internalValue.value = newVal || ''
    }
  }
)
</script>

<template>
  <v-text-field
    v-model="internalValue"
    :placeholder="placeholder || t('reports.searchPlaceholder')"
    density="compact"
    variant="outlined"
    hide-details
    prepend-inner-icon="mdi-magnify"
    clearable
    :class="props.uiKitDemo ? 'ui-kit-report-field' : 'report-search-field'"
  />
</template>

<style scoped>
.report-search-field :deep(.v-field) {
  background-color: var(--ui-kit-surface) !important;
  border-radius: 12px;
  color: var(--ui-kit-text-primary);
  font-size: 0.9rem;
}
.report-search-field :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}
.report-search-field :deep(.v-field:hover .v-field__outline) {
  --v-field-border-opacity: 0.45;
}
</style>
