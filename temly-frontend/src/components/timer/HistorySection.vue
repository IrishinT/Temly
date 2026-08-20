<script setup lang="ts">
import { ref, computed } from 'vue'
import dayjs from 'dayjs'
import { buildWeekStructure } from '@/utils/history'

import WeekHeader from './WeekHeader.vue'
import TimeEntryDay from './TimeEntryDay.vue'

import type { ProjectResponse, TimeEntryResponse, UpdateTimeEntryRequest } from '@/types/api'
import type { HistoryEntryGroup } from '@/types/history'

const props = defineProps<{
  entries: TimeEntryResponse[]
  projects: ProjectResponse[]
  isLoading: boolean
}>()

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: HistoryEntryGroup): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'update-group-project', payload: { group: HistoryEntryGroup; projectId: number | null }): void
  (e: 'update-group-description', payload: { group: HistoryEntryGroup; description: string | null }): void
}>()

// Дата для навигации по неделям
const targetDate = ref(new Date())

// Вычисляем структуру недели из переданных записей
const weekSummary = computed(() => {
  return buildWeekStructure(props.entries, targetDate.value)
})

// Проверяем, текущая ли сейчас неделя (для кнопки "Эта неделя")
const isCurrentWeek = computed(() => {
  return dayjs(targetDate.value).isSame(dayjs(), 'isoWeek')
})

// Навигация
function prevWeek() {
  targetDate.value = dayjs(targetDate.value).subtract(1, 'week').toDate()
}
function nextWeek() {
  targetDate.value = dayjs(targetDate.value).add(1, 'week').toDate()
}
function thisWeek() {
  targetDate.value = new Date()
}
</script>

<template>
  <section class="history-section">
    <!-- Навигация по неделям -->
    <WeekHeader
      :week-label="weekSummary.weekLabel"
      :total-duration="weekSummary.totalDuration"
      :is-current-week="isCurrentWeek"
      class="mb-6"
      @prev-week="prevWeek"
      @next-week="nextWeek"
      @this-week="thisWeek"
    />

    <!-- Состояния загрузки и пустоты -->
    <div v-if="isLoading" class="loading-state text-medium-emphasis">
      <v-progress-circular indeterminate size="24" class="mr-3" color="primary"></v-progress-circular>
      <span>Загрузка данных...</span>
    </div>
    
    <div v-else-if="weekSummary.days.length === 0" class="empty-state">
      <p>Записей за эту неделю нет.</p>
      <v-btn 
        v-if="!isCurrentWeek" 
        variant="outlined" 
        color="var(--text)" 
        class="mt-4 text-none"
        @click="thisWeek"
      >
        Вернуться на текущую неделю
      </v-btn>
    </div>

    <!-- Список дней с записями -->
    <div v-else class="days-list">
      <TimeEntryDay
        v-for="day in weekSummary.days"
        :key="day.dateKey"
        :day="day"
        :projects="projects"
        :all-entries="entries"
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
.history-section {
  background: transparent;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  flex: 1;
}
.days-list {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.empty-state, .loading-state {
  text-align: center;
  padding: 3rem 2rem;
  color: var(--text);
  background: var(--code-bg);
  border: 1px dashed var(--border);
  border-radius: 12px;
}
.mb-6 {
  margin-bottom: 1.5rem;
}
.mt-4 {
  margin-top: 1rem;
}
</style>