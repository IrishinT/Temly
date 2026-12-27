<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'

import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import FormControls from '@/common/components/FormControls.vue'
import WeekHeader from './WeekHeader.vue'
import TimeEntryDay from './TimeEntryDay.vue'

import type { SuggestedTask, TimerEntryGroupDto, TimeEntryResponse, UpdateTimeEntryRequest, TimerWeekResponse } from '@/modules/tracker/types'

const { t, locale } = useI18n()

const props = defineProps<{
  weekSummary?: TimerWeekResponse
  isLoading: boolean
  error?: boolean
  denied?: boolean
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
  (e: 'retry'): void
  (e: 'update-group-task', payload: { group: TimerEntryGroupDto; task: SuggestedTask }): void
}>()

const isCurrentWeek = computed(() => dayjs(props.targetDate).isSame(dayjs(), 'isoWeek'))

const visibleDays = computed(() => props.weekSummary?.days.filter(day => day.groups.length > 0) ?? [])

const weekLabel = computed(() => {
  if (!props.weekSummary) return ''
  const format = new Intl.DateTimeFormat(locale.value, { dateStyle: 'medium' })
  return format.formatRange(dayjs(props.weekSummary.startDate).toDate(), dayjs(props.weekSummary.endDate).toDate())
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
</script>

<template>
  <section class="history-section">
    <WeekHeader
      :week-label="weekLabel"
      :total-duration="totalDuration"
      :is-current-week="isCurrentWeek"
      @prev-week="prevWeek"
      @next-week="nextWeek"
      @this-week="thisWeek"
    />

    <LoadingIndicator v-if="isLoading" class="py-10">{{ t('tracker.loading') }}</LoadingIndicator>
    <EmptyState v-else-if="denied" bare size="section" icon="mdi-lock-outline" :title="t('tracker.noAccess')" />
    <EmptyState v-else-if="error" bare size="section" icon="mdi-alert-circle-outline" :title="t('tracker.weekError')">
      <template #actions>
        <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="emit('retry')">{{ t('common.retry') }}</BaseButton>
      </template>
    </EmptyState>
    <EmptyState v-else-if="!visibleDays.length" size="section" icon="mdi-clock-outline" :title="t('tracker.emptyWeek')" :subtitle="t('tracker.emptyWeekHint')">
      <template v-if="!isCurrentWeek" #actions>
        <BaseButton kind="outlined" @click="thisWeek">{{ t('tracker.returnToCurrentWeek') }}</BaseButton>
      </template>
    </EmptyState>

    <!-- Список дней с записями -->
    <FormControls v-else fill="light">
      <div class="days-list">
        <TimeEntryDay
          v-for="day in visibleDays"
          :key="day.date"
          :day="day"
          @update="emit('update', $event)"
          @delete-entry="emit('delete-entry', $event)"
          @delete-group="emit('delete-group', $event)"
          @update-group-project="emit('update-group-project', $event)"
          @update-group-tags="emit('update-group-tags', $event)"
          @update-group-description="emit('update-group-description', $event)"
          @continue="emit('continue', $event)"
          @update-group-task="emit('update-group-task', $event)"
        />
      </div>
    </FormControls>
  </section>
</template>

<style scoped>
.history-section, .days-list { display: flex; flex-direction: column; gap: var(--space-4); }
</style>
