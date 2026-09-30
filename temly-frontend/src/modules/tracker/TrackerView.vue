<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import dayjs from 'dayjs'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { api } from '@/common/api/client'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'

import ActiveTimer from './components/ActiveTimer.vue'
import HistorySection from './components/HistorySection.vue'
import { flattenWeek } from './utils/history'

import type { 
  TimeEntryResponse, 
  UpdateTimeEntryRequest, 
  TimerWeekResponse, 
  TimerEntryGroupDto,
  BatchUpdateRequest,
  BatchDeleteRequest
} from '@/modules/tracker/types'

const timer = useTimerStore()
const queryClient = useQueryClient()

const targetDate = ref(new Date())

const { data: weekData, isLoading } = useQuery({
  queryKey: ['timer-week', targetDate],
  queryFn: async () => {
    const dateStr = dayjs(targetDate.value).format('YYYY-MM-DD')
    const tz = Intl.DateTimeFormat().resolvedOptions().timeZone
    const res = await api.get<TimerWeekResponse>('/timer/week', { params: { date: dateStr, tz } })
    return res.data
  },
  staleTime: 0, // задержка кеша
  refetchOnMount: 'always'
})

const allEntries = computed(() => flattenWeek(weekData.value))

// Одиночные операции
const updateEntryMutation = useMutation({
  mutationFn: ({ id, data }: { id: number; data: UpdateTimeEntryRequest }) => api.put(`/timer/${id}`, data),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

const deleteEntryMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/timer/${id}`),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

// Пакетные (батч) операции
const batchUpdateMutation = useMutation({
  mutationFn: (payload: BatchUpdateRequest) => api.patch('/timer/batch-update', payload),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

const batchDeleteMutation = useMutation({
  mutationFn: (payload: BatchDeleteRequest) => api.post('/timer/batch-delete', payload),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  updateEntryMutation.mutate({ id, data })
}

function handleDeleteEntry(entry: TimeEntryResponse) {
  deleteEntryMutation.mutate(entry.id)
}

// Пакетное удаление группы
function handleDeleteGroup(group: TimerEntryGroupDto) {
  const ids = group.entries.map(i => i.id)
  batchDeleteMutation.mutate({ ids })
}

// Пакетное обновление проекта у группы
function handleUpdateGroupProject({ group, projectId }: { group: TimerEntryGroupDto; projectId: number | null }) {
  const ids = group.entries.map(i => i.id)
  batchUpdateMutation.mutate({
    ids,
    projectId: projectId ?? undefined,
    clearProject: projectId === null
  })
}

// Пакетное обновление тегов у группы
function handleUpdateGroupTags({ group, tagIds }: { group: TimerEntryGroupDto; tagIds: number[] }) {
  const ids = group.entries.map(i => i.id)
  batchUpdateMutation.mutate({ ids, tagIds })
}

// Пакетное обновление описания у группы
function handleUpdateGroupDescription({ group, description }: { group: TimerEntryGroupDto; description: string | null }) {
  const ids = group.entries.map(i => i.id)
  batchUpdateMutation.mutate({ ids, description: description || '' })
}

// Остановка активной задачи прямо из строки списка
async function handleStopEntry() {
  await timer.stop()
  queryClient.invalidateQueries({ queryKey: ['timer-week'] })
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

    queryClient.invalidateQueries({ queryKey: ['timer-week'] })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (err) {
    console.error('Ошибка запуска:', err)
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
        @timer-started="() => queryClient.invalidateQueries({ queryKey: ['timer-week'] })"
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
        @stop="handleStopEntry"
        @update-group-project="handleUpdateGroupProject"
        @update-group-tags="handleUpdateGroupTags"
        @update-group-description="handleUpdateGroupDescription"
        @change-date="targetDate = $event"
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