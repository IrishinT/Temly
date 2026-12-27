<script setup lang="ts">
import { computed } from 'vue'
import { formatDurationClock, formatDayTitle } from '@/modules/tracker/utils/history'
import type { SuggestedTask, TimeEntryResponse, UpdateTimeEntryRequest, TimerDayGroupDto, TimerEntryGroupDto } from '@/modules/tracker/types'
import TimeEntryGroupRow from './TimeEntryGroupRow.vue'

const props = defineProps<{ day: TimerDayGroupDto }>()

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: TimerEntryGroupDto): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'update-group-project', payload: { group: TimerEntryGroupDto; projectId: number | null }): void
  (e: 'update-group-description', payload: { group: TimerEntryGroupDto; description: string | null }): void
  (e: 'update-group-tags', payload: { group: TimerEntryGroupDto; tagIds: number[] }): void
  (e: 'update-group-task', payload: { group: TimerEntryGroupDto; task: SuggestedTask }): void
}>()

const formattedDayTotal = computed(() => formatDurationClock(props.day.totalDurationSeconds))
const displayDayTitle = computed(() => formatDayTitle(props.day.date))
</script>

<template>
  <section class="d-flex flex-column ga-2">
    <!-- Шапка дня на Vuetify -->
    <v-card
      variant="flat"
      class="day-header pa-2 px-3 rounded-md d-flex align-center justify-space-between"
    >
      <span class="day-title text-capitalize font-weight-bold">{{ displayDayTitle }}</span>
      <span class="day-total font-weight-bold">{{ formattedDayTotal }}</span>
    </v-card>

    <!-- Список задач дня -->
    <div class="d-flex flex-column ga-2">
      <TimeEntryGroupRow
        v-for="entryGroup in day.groups"
        :key="entryGroup.groupKey"
        :group="entryGroup"
        @update="emit('update', $event)"
        @delete-entry="emit('delete-entry', $event)"
        @delete-group="emit('delete-group', $event)"
        @update-group-project="emit('update-group-project', $event)"
        @update-group-description="emit('update-group-description', $event)"
        @continue="emit('continue', $event)"
        @update-group-tags="emit('update-group-tags', $event)"
        @update-group-task="emit('update-group-task', $event)"
      />
    </div>
  </section>
</template>

<style scoped>
.day-header {
  background: var(--surface);
  border: 1px solid var(--border);
  border-left: 3px solid var(--primary);
}

.day-title {
  font-size: var(--type-control-size);
  color: var(--text-primary);
}

.day-total {
  font-size: var(--type-card-size);
  font-variant-numeric: tabular-nums;
  font-family: var(--v-font-body);
  color: var(--text-secondary);
}
</style>
