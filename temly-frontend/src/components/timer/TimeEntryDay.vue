<script setup lang="ts">
import { computed } from 'vue'
import { formatDurationClock } from '@/utils/history'
import type { ProjectResponse, TimeEntryResponse, UpdateTimeEntryRequest } from '@/types/api'
import type { HistoryDayGroup, HistoryEntryGroup } from '@/types/history'
import TimeEntryGroupRow from './TimeEntryGroupRow.vue'

const props = withDefaults(
  defineProps<{
    day: HistoryDayGroup
    projects: ProjectResponse[]
    allEntries?: TimeEntryResponse[]
  }>(),
  {
    allEntries: () => []
  }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: HistoryEntryGroup): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'update-group-project', payload: { group: HistoryEntryGroup; projectId: number | null }): void
  (e: 'update-group-description', payload: { group: HistoryEntryGroup; description: string | null }): void
}>()

const formattedDayTotal = computed(() => formatDurationClock(props.day.totalDuration))
</script>

<template>
  <section class="d-flex flex-column ga-2 mb-6">
    <!-- Шапка дня на Vuetify -->
    <v-card
      variant="flat"
      class="day-header pa-2 px-3 rounded-md d-flex align-center justify-space-between"
    >
      <span class="day-title text-capitalize font-weight-bold">{{ day.dayTitle }}</span>
      <span class="day-total font-weight-bold">{{ formattedDayTotal }}</span>
    </v-card>

    <!-- Список задач дня -->
    <div class="d-flex flex-column ga-2" v-auto-animate>
      <TimeEntryGroupRow
        v-for="entryGroup in day.entryGroups"
        :key="entryGroup.groupKey"
        :group="entryGroup"
        :projects="projects"
        :allEntries="allEntries"
        @update="emit('update', $event)"
        @delete-entry="emit('delete-entry', $event)"
        @delete-group="emit('delete-group', $event)"
        @update-group-project="emit('update-group-project', $event)"
        @update-group-description="emit('update-group-description', $event)"
        @continue="emit('continue', $event)"
      />
    </div>
  </section>
</template>

<style scoped>
.day-header {
  background: var(--code-bg) !important;
  border-left: 3px solid var(--accent) !important;
  border: 1px solid var(--border);
}

.day-title {
  font-size: 0.9rem;
  color: var(--text-h);
}

.day-total {
  font-size: 0.95rem;
  font-family: var(--mono);
  color: var(--text);
}
</style>