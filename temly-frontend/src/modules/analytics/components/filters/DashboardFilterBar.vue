<script setup lang="ts">
import DateRangePresetPicker from '../DateRangePresetPicker.vue'
import type { DashboardFilterState } from '../../types'

defineProps<{ filters: DashboardFilterState }>()
</script>

<template>
  <v-card class="filter-panel pa-4 rounded-xl border mb-6" elevation="0">
    <DateRangePresetPicker
      v-model:from="filters.from"
      v-model:to="filters.to"
    />
  </v-card>
</template>

<style scoped>
.filter-panel { 
  background: var(--code-bg) !important; 
  border-color: var(--border) !important; 
  display: inline-flex;
  align-items: center;
}
</style>