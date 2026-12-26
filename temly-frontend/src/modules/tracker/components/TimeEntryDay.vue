<script setup lang="ts">
import { computed } from 'vue'
import { formatDurationClock, formatDayTitle } from '@/modules/tracker/utils/history'
import type { TimeEntryResponse, UpdateTimeEntryRequest, TimerDayGroupDto, TimerEntryGroupDto } from '@/modules/tracker/types'
import TimeEntryGroupRow from './TimeEntryGroupRow.vue'

const props = withDefaults(
  defineProps<{
    day: TimerDayGroupDto
    allEntries?: TimeEntryResponse[]
  }>(),
  { allEntries: () => [] }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: TimerEntryGroupDto): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'update-group-project', payload: { group: TimerEntryGroupDto; projectId: number | null }): void
  (e: 'update-group-description', payload: { group: TimerEntryGroupDto; description: string | null }): void
  (e: 'update-group-tags', payload: { group: TimerEntryGroupDto; tagIds: number[] }): void
  (e: 'stop', entry: TimeEntryResponse): void
}>()

const formattedDayTotal = computed(() => formatDurationClock(props.day.totalDurationSeconds))
const displayDayTitle = computed(() => formatDayTitle(props.day.date))
</script>

<template>
  <section class="d-flex flex-column ga-2 mb-6">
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
        :allEntries="allEntries"
        @update="emit('update', $event)"
        @delete-entry="emit('delete-entry', $event)"
        @delete-group="emit('delete-group', $event)"
        @update-group-project="emit('update-group-project', $event)"
        @update-group-description="emit('update-group-description', $event)"
        @continue="emit('continue', $event)"
        @update-group-tags="emit('update-group-tags', $event)"
        @stop="emit('stop', $event)"
      />
    </div>
  </section>
</template>

<style scoped>
.day-header {
  background: var(--ui-kit-surface) !important;
  border-left: 3px solid var(--ui-kit-primary) !important;
  border: 1px solid var(--ui-kit-border);
}

.day-title {
  font-size: 0.9rem;
  color: var(--ui-kit-text-primary);
}

.day-total {
  font-size: 0.95rem;
  font-family: var(--v-font-body);
  color: var(--ui-kit-text-secondary);
}
</style>
