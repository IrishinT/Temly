<script setup lang="ts">
import { VueDatePicker } from '@vuepic/vue-datepicker'
import '@vuepic/vue-datepicker/dist/main.css'
import { currentDateLocale } from '@/common/locales'

const props = withDefaults(defineProps<{ displayValue: string; uiKitDemo?: boolean }>(), { uiKitDemo: false })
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
        :class="props.uiKitDemo ? 'ui-kit-report-field' : 'date-range-trigger'"
      />
    </template>
  </VueDatePicker>
</template>

<style scoped>
.date-range-trigger :deep(.v-field) {
  background-color: var(--card-bg);
  border-radius: 8px;
  color: var(--text-h);
  cursor: pointer;
  font-size: 0.9rem;
}

.date-range-trigger :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

:global(.dp--menu.temly-date-range-menu) {
  --dp-background-color: var(--card-bg);
  --dp-text-color: var(--text-h);
  --dp-border-color: rgba(255, 255, 255, 0.2);
  --dp-menu-border-color: var(--dp-border-color);
  --dp-border-color-hover: rgba(255, 255, 255, 0.5);
  --dp-primary-color: var(--accent);
  --dp-border-radius: 8px;
  font-family: var(--sans);
}
</style>
