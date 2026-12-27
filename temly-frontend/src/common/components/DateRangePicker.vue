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


<style>
.dp--menu.temly-date-range-menu {
  --dp-background-color: var(--surface-elevated);
  --dp-text-color: var(--text-primary);
  --dp-primary-color: var(--primary);
  --dp-primary-text-color: var(--calendar-range-text);
  --dp-secondary-color: var(--text-secondary);
  --dp-border-color: var(--border);
  --dp-menu-border-color: var(--border);
  --dp-border-color-hover: var(--control-border);
  --dp-border-color-focus: var(--primary);
  --dp-hover-color: var(--selection-hover);
  --dp-hover-text-color: var(--text-primary);
  --dp-range-between-dates-background-color: var(--calendar-range-fill);
  --dp-range-between-dates-text-color: var(--text-primary);
  --dp-range-between-border-color: transparent;
  --dp-border-radius: 14px;
  --dp-cell-border-radius: 8px;
  --dp-font-size: var(--type-control-size);
  --dp-menu-padding: 8px 10px;
  --dp-calendar-wrap-padding: 0 7px;
  --dp-cell-padding: 6px;
  --dp-month-year-row-button-size: 28px;
  --dp-icon-color: var(--text-primary);
  --dp-hover-icon-color: var(--text-primary);
  --dp-font-family: var(--v-font-body);
  border-radius: var(--dp-border-radius);
  box-shadow: var(--popup-shadow);
}
.dp--menu.temly-date-range-menu .dp--month-year-select-base {
  color: var(--text-primary);
  font-size: var(--type-control-size);
  font-weight: 600;
}
.dp--menu.temly-date-range-menu .dp--calendar-header-item {
  color: var(--text-secondary);
  font-size: var(--type-caption-size);
  font-weight: 500;
}
.dp--menu.temly-date-range-menu .dp--cell-inner {
  color: var(--text-primary);
  font-size: var(--type-control-size);
  font-weight: 500;
}
.dp--menu.temly-date-range-menu .dp--cell-inner.dp--cell-offset:not(.dp--active) {
  color: var(--text-secondary) !important;
}
.dp--menu.temly-date-range-menu .dp--active {
  color: var(--calendar-range-text) !important;
}
.dp--menu.temly-date-range-menu .dp--range-border-start.dp--active {
  z-index: 1;
  border-radius: 4px !important;
  background: var(--calendar-range-start) !important;
}
.dp--menu.temly-date-range-menu .dp--range-border-end.dp--active {
  z-index: 1;
  border-radius: 4px !important;
  background: var(--calendar-range-end) !important;
}
.dp--menu.temly-date-range-menu .dp--range-border-start.dp--range-border-end.dp--active {
  border-radius: 4px !important;
}
.dp--menu.temly-date-range-menu .dp--range-between {
  border: 0 !important;
  border-radius: 0 !important;
  background: var(--calendar-range-fill) !important;
  color: var(--text-primary) !important;
}
.dp--menu.temly-date-range-menu .dp--today {
  position: relative;
  border-color: transparent !important;
}
.dp--menu.temly-date-range-menu .dp--today::after {
  position: absolute;
  bottom: 3px;
  left: 50%;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--calendar-today);
  content: '';
  transform: translateX(-50%);
}
.dp--menu.temly-date-range-menu .dp--today.dp--active::after {
  background: var(--calendar-range-text);
}
.dp--menu.temly-date-range-menu .dp--inner-nav {
  border-radius: 8px;
  background: transparent;
  color: var(--text-secondary);
  box-shadow: none;
  transition: background-color var(--motion-standard) ease, color var(--motion-standard) ease;
}
.dp--menu.temly-date-range-menu .dp--inner-nav:not(.dp--inner-nav-disabled):hover,
.dp--menu.temly-date-range-menu .dp--month-year-select-base:hover {
  background: var(--selection-hover);
  color: var(--text-primary);
}
.dp--menu.temly-date-range-menu .dp--inner-nav:not(.dp--inner-nav-disabled):hover {
  background: var(--selection-hover);
  color: var(--text-primary);
}
.dp--menu.temly-date-range-menu .dp--inner-nav:not(.dp--inner-nav-disabled):active {
  background: var(--selection-hover);
  color: var(--text-primary);
}
.dp--menu.temly-date-range-menu .dp--inner-nav:focus-visible,
.dp--menu.temly-date-range-menu .dp--month-year-select-base:focus-visible {
  outline: 2px solid var(--primary);
  outline-offset: 1px;
}

</style>
