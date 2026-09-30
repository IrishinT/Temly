<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import dayjs from 'dayjs'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { api } from '@/common/api/client'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'

import ActiveTimer from './components/ActiveTimer.vue'
import HistorySection from './components/HistorySection.vue'
import { flattenWeek } from './utils/history'

import type { TimeEntryResponse, UpdateTimeEntryRequest, TimerWeekResponse, TimerEntryGroupDto } from '@/modules/tracker/types'

const timer = useTimerStore()
const queryClient = useQueryClient()

// Управление датой на уровне страницы
const targetDate = ref(new Date())

// Загрузка серверной недельной структуры
const { data: weekData, isLoading } = useQuery({
  queryKey: ['timer-week', targetDate],
  queryFn: async () => {
    const dateStr = dayjs(targetDate.value).format('YYYY-MM-DD')
    const tz = Intl.DateTimeFormat().resolvedOptions().timeZone
    const res = await api.get<TimerWeekResponse>('/timer/week', { params: { date: dateStr, tz } })
    return res.data
  }
})

// Плоский список для передачи в таймер (для валидации наложений)
const allEntries = computed(() => flattenWeek(weekData.value))

// Временные мутации (перепишем на batch-запросы в шаге 3.3)
const updateEntryMutation = useMutation({
  mutationFn: ({ id, data }: { id: number; data: UpdateTimeEntryRequest }) => api.put(`/timer/${id}`, data),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

const deleteEntryMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/timer/${id}`),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

const deleteGroupMutation = useMutation({
  mutationFn: (ids: number[]) => Promise.all(ids.map(id => api.delete(`/timer/${id}`))),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  updateEntryMutation.mutate({ id, data })
}

function handleDeleteEntry(entry: TimeEntryResponse) {
  deleteEntryMutation.mutate(entry.id)
}

function handleDeleteGroup(group: TimerEntryGroupDto) {
  deleteGroupMutation.mutate(group.entries.map(i => i.id))
}

function handleUpdateGroupProject({ group, projectId }: { group: TimerEntryGroupDto; projectId: number | null }) {
  group.entries.forEach(item => {
    updateEntryMutation.mutate({ id: item.id, data: { projectId, startTime: item.startTime, endTime: item.endTime } })
  })
}

function handleUpdateGroupDescription({ group, description }: { group: TimerEntryGroupDto; description: string | null }) {
  group.entries.forEach(item => {
    updateEntryMutation.mutate({ id: item.id, data: { description, projectId: item.projectId, startTime: item.startTime, endTime: item.endTime } })
  })
}

function handleUpdateGroupTags({ group, tagIds }: { group: TimerEntryGroupDto; tagIds: number[] }) {
  group.entries.forEach(item => {
    updateEntryMutation.mutate({ 
      id: item.id, 
      data: { tagIds, description: item.description, projectId: item.projectId, startTime: item.startTime, endTime: item.endTime } 
    })
  })
}

async function handleContinue(entry: TimeEntryResponse) {
  if (timer.isRunning) {
    await timer.stop()
    queryClient.invalidateQueries({ queryKey: ['timer-week'] })
  }

  try {
    await timer.start({
      description: entry.description || undefined,
      projectId: entry.projectId || null,
      tagIds: entry.tags ? entry.tags.map(t => t.id) : []
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (err) {
    console.error('Ошибка продолжения таймера:', err)
  }
}

onMounted(() => {
  timer.checkActiveTimer()
})
</script>

<template>
  <div class="tracker-view">
    <header class="tracker-header">
      <ActiveTimer
        :all-entries="allEntries"
        @timer-stopped="() => queryClient.invalidateQueries({ queryKey: ['timer-week'] })"
        @entry-created="() => queryClient.invalidateQueries({ queryKey: ['timer-week'] })"
      />
    </header>

    <main>
      <HistorySection
        :week-summary="weekData"
        :is-loading="isLoading"
        :target-date="targetDate"
        @update="handleUpdateEntry"
        @delete-entry="handleDeleteEntry"
        @delete-group="handleDeleteGroup"
        @continue="handleContinue"
        @update-group-project="handleUpdateGroupProject"
        @update-group-description="handleUpdateGroupDescription"
        @change-date="targetDate = $event"
        @update-group-tags="handleUpdateGroupTags"
      />
    </main>
  </div>
</template>

<style scoped>
.tracker-view {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
  flex: 1;
}
.tracker-header {
  position: sticky;
  top: 1rem;
  z-index: 10;
}
</style>