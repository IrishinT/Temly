<script setup lang="ts">
import DateRangePicker from '@/common/components/DateRangePicker.vue'
import { useDatePresets } from '../composables/useDatePresets'

const props = defineProps<{
  from: string
  to: string
  uiKitDemo?: boolean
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
        :menu-props="props.uiKitDemo ? { contentClass: 'selection-menu selection-menu--report ui-type-menu' } : undefined"
        :class="props.uiKitDemo && 'form-field ui-type-control'"
        hide-details
        prepend-inner-icon="mdi-format-list-bulleted"
      />
    </div>

    <div class="date-picker-wrapper">
      <DateRangePicker v-model="dateRange" :display-value="formattedDateRange" :field-variant="props.uiKitDemo ? 'light' : 'surface'" />
    </div>
  </div>
</template>

<style scoped>
.preset-select { width: 195px; flex-shrink: 0; }
.date-picker-wrapper { width: 255px; flex-shrink: 0; }
</style>
