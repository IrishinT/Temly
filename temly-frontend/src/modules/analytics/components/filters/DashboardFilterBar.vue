<script setup lang="ts">
import DateRangePresetPicker from '../DateRangePresetPicker.vue'
import type { DashboardFilterState } from '../../types'

const props = defineProps<{ filters: DashboardFilterState; uiKitDemo?: boolean }>()
const emit = defineEmits<{ (e: 'update:filters', value: DashboardFilterState): void }>()

// Фильтры принадлежат родителю: компонент отправляет новое состояние, а не меняет props
function patch(values: Partial<DashboardFilterState>) {
  emit('update:filters', { ...props.filters, ...values })
}
</script>

<template>
  <v-card class="filter-panel pa-4 rounded-xl border mb-6" elevation="0">
    <DateRangePresetPicker
      :from="filters.from"
      :to="filters.to"
      :ui-kit-demo="props.uiKitDemo"
      @update:from="patch({ from: $event })"
      @update:to="patch({ to: $event })"
    />
  </v-card>
</template>

<style scoped>
.filter-panel {
  background: var(--ui-kit-surface) !important;
  border-color: var(--ui-kit-border) !important;
  display: inline-flex;
  align-items: center;
}
</style>
