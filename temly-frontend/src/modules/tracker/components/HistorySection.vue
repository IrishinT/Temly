<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'

import WeekHeader from './WeekHeader.vue'
import TimeEntryDay from './TimeEntryDay.vue'

import type { TimerEntryGroupDto, TimeEntryResponse, UpdateTimeEntryRequest, TimerWeekResponse } from '@/modules/tracker/types'

const { t } = useI18n()

const props = defineProps<{
  weekSummary?: TimerWeekResponse
  isLoading: boolean
  targetDate: Date
}>()

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: TimerEntryGroupDto): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'update-group-project', payload: { group: TimerEntryGroupDto; projectId: number | null }): void
  (e: 'update-group-description', payload: { group: TimerEntryGroupDto; description: string | null }): void
  (e: 'change-date', date: Date): void
  (e: 'update-group-tags', payload: { group: TimerEntryGroupDto; tagIds: number[] }): void
  (e: 'stop', entry: TimeEntryResponse): void
}>()

const isCurrentWeek = computed(() => dayjs(props.targetDate).isSame(dayjs(), 'isoWeek'))

const visibleDays = computed(() => {
  if (!props.weekSummary) return []

  const today = dayjs().startOf('day')

  return props.weekSummary.days.filter(day => {
    const dayDate = dayjs(day.date).startOf('day')

    // Отсекаем будущее (дни после сегодня не показываем, если в них нет записей)
    if (dayDate.isAfter(today) && day.groups.length === 0) {
      return false
    }

    // Скрываем пустые дни (показываем только те, где реально есть задачи)
    return day.groups.length > 0
  })
})

const weekLabel = computed(() => {
  if (!props.weekSummary) return ''
  const s = dayjs(props.weekSummary.startDate).format('D MMM')
  const e = dayjs(props.weekSummary.endDate).format('D MMM YYYY')
  return `${s} — ${e}`
})

const totalDuration = computed(() => props.weekSummary?.weekTotalDurationSeconds || 0)

function prevWeek() {
  emit('change-date', dayjs(props.targetDate).subtract(1, 'week').toDate())
}
function nextWeek() {
  emit('change-date', dayjs(props.targetDate).add(1, 'week').toDate())
}
function thisWeek() {
  emit('change-date', new Date())
}

// Извлекаем все плоские записи для проброса в TimeEntryDay
const allEntriesFlat = computed(() => {
  if (!props.weekSummary) return []
  return props.weekSummary.days.flatMap(d => d.groups.flatMap(g => g.entries))
})
</script>

<template>
  <section class="history-section">
    <WeekHeader
      :week-label="weekLabel"
      :total-duration="totalDuration"
      :is-current-week="isCurrentWeek"
      class="mb-6"
      @prev-week="prevWeek"
      @next-week="nextWeek"
      @this-week="thisWeek"
    />

    <div v-if="isLoading" class="loading-state text-medium-emphasis">
      <v-progress-circular indeterminate size="24" class="mr-3" color="primary"></v-progress-circular>
      <span>{{ t('tracker.loading') }}</span>
    </div>

    <!-- Заглушка, если за неделю нет ни одной записи -->
    <div v-else-if="visibleDays.length === 0" class="empty-state">
      <p>{{ t('tracker.emptyWeek') }}</p>
      <v-btn
        v-if="!isCurrentWeek"
        variant="outlined"
        color="var(--ui-kit-text-secondary)"
        class="mt-4 text-none"
        @click="thisWeek"
      >
        {{ t('tracker.returnToCurrentWeek') }}
      </v-btn>
    </div>

    <!-- Список дней с записями -->
    <div v-else class="days-list">
      <TimeEntryDay
        v-for="day in visibleDays"
        :key="day.date"
        :day="day"
        :all-entries="allEntriesFlat"
        @update="emit('update', $event)"
        @delete-entry="emit('delete-entry', $event)"
        @delete-group="emit('delete-group', $event)"
        @update-group-project="emit('update-group-project', $event)"
        @update-group-tags="emit('update-group-tags', $event)"
        @update-group-description="emit('update-group-description', $event)"
        @continue="emit('continue', $event)"
        @stop="emit('stop', $event)"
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
  color: var(--ui-kit-text-secondary);
  background: var(--ui-kit-surface);
  border: 1px dashed var(--ui-kit-border);
  border-radius: 12px;
}
.mb-6 { margin-bottom: 1.5rem; }
.mt-4 { margin-top: 1rem; }
</style>
