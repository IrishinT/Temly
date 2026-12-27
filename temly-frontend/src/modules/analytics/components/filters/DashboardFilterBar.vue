<script setup lang="ts">
import FormControls from '@/common/components/FormControls.vue'
import DateRangePresetPicker from '../DateRangePresetPicker.vue'
import type { DashboardFilterState } from '../../types'

const props = defineProps<{ filters: DashboardFilterState }>()
const emit = defineEmits<{ (e: 'update:filters', value: DashboardFilterState): void }>()

// Фильтры принадлежат родителю: компонент отправляет новое состояние, а не меняет props
function patch(values: Partial<DashboardFilterState>) {
  emit('update:filters', { ...props.filters, ...values })
}
</script>

<template>
  <FormControls fill="light" typography="control" menu-typography="menu">
    <v-card class="pa-4 rounded-xl border d-inline-flex" elevation="0">
      <DateRangePresetPicker
        :from="filters.from"
        :to="filters.to"
        @update:from="patch({ from: $event })"
        @update:to="patch({ to: $event })"
      />
    </v-card>
  </FormControls>
</template>
