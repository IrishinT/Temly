<script setup lang="ts">
import { VueDatePicker } from '@vuepic/vue-datepicker'
import '@vuepic/vue-datepicker/dist/main.css'
import { currentDateLocale } from '@/common/locales'

const props = withDefaults(defineProps<{ displayValue: string; fieldVariant?: 'surface' | 'light' }>(), { fieldVariant: 'surface' })
const range = defineModel<[Date, Date] | null>({ required: true })
</script>

<template>
  <VueDatePicker
    v-model="range"
    :range="{ partialRange: false }"
    dark
    auto-apply
    :locale="currentDateLocale"
    :time-config="{ enableTimePicker: false }"
    :ui="{ menu: 'temly-date-range-menu' }"
    teleport="body"
  >
    <template #trigger>
      <v-text-field
        :model-value="displayValue"
        readonly
        density="compact"
        variant="outlined"
        hide-details
        prepend-inner-icon="mdi-calendar-range"
        :class="props.fieldVariant === 'light' ? 'form-field' : 'date-range-trigger'"
      />
    </template>
  </VueDatePicker>
</template>

<style scoped>
.date-range-trigger :deep(.v-field) {
  background-color: var(--surface);
  border-radius: 8px;
  color: var(--text-primary);
  cursor: pointer;
  font-size: 0.9rem;
}

.date-range-trigger :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

</style>
