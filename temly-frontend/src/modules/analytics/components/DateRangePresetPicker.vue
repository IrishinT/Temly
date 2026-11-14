<script setup lang="ts">
import { VueDatePicker } from '@vuepic/vue-datepicker'
import '@vuepic/vue-datepicker/dist/main.css'
import { currentDateLocale } from '@/common/locales'
import { useDatePresets } from '../composables/useDatePresets'

const props = defineProps<{
  from: string
  to: string
}>()

const emit = defineEmits<{
  (e: 'update:from', val: string): void
  (e: 'update:to', val: string): void
}>()

const { presetsList, selectedPreset, dateRange, formattedDateRange } = useDatePresets(props, emit)
</script>

<template>
  <div class="d-flex align-center flex-wrap ga-3">
    <div class="preset-select">
      <v-select
        v-model="selectedPreset"
        :items="presetsList"
        item-title="title"
        item-value="value"
        density="compact"
        variant="outlined"
        hide-details
        prepend-inner-icon="mdi-format-list-bulleted"
      />
    </div>

    <div class="date-picker-wrapper">
      <VueDatePicker
        v-model="dateRange"
        range
        dark
        auto-apply
        :locale="currentDateLocale"
        :enable-time-picker="false"
        teleport="body"
        class="custom-dp"
      >
        <template #trigger>
          <v-text-field
            :model-value="formattedDateRange"
            readonly
            density="compact"
            variant="outlined"
            hide-details
            prepend-inner-icon="mdi-calendar-range"
            class="pointer-cursor"
          />
        </template>
      </VueDatePicker>
    </div>
  </div>
</template>

<style scoped>
.preset-select { width: 195px; flex-shrink: 0; }
.date-picker-wrapper { width: 255px; flex-shrink: 0; }
.pointer-cursor :deep(.v-field) { cursor: pointer !important; }

:deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 8px;
  color: var(--text-h);
  font-size: 0.9rem;
}
:deep(.v-field__outline) { --v-field-border-opacity: 0.2; }

.custom-dp {
  --dp-background-color: var(--card-bg);
  --dp-text-color: var(--text-h);
  --dp-border-color: rgba(255, 255, 255, 0.2);
  --dp-border-color-hover: rgba(255, 255, 255, 0.5);
  --dp-primary-color: var(--accent);
  --dp-border-radius: 8px;
  font-family: inherit;
}
</style>
