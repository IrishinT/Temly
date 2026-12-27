<script setup lang="ts">
import { getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref, onMounted, computed, provide } from 'vue'
import dayjs from 'dayjs'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { api } from '@/common/api/client'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { useEventListener } from '@vueuse/core'
import { useNotificationStore } from '@/common/stores/notification'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { useI18n } from 'vue-i18n'
import ActiveTimer from './components/ActiveTimer.vue'
import HistorySection from './components/HistorySection.vue'
import { flattenWeek } from './utils/history'

import type {
  TimeEntryResponse,
  UpdateTimeEntryRequest,
  TimerWeekResponse,
  TimerEntryGroupDto,
  BatchUpdateRequest,
  BatchDeleteRequest,
  SuggestedTask
} from '@/modules/tracker/types'

const { t } = useI18n()
const timer = useTimerStore()
const queryClient = useQueryClient()
const notify = useNotificationStore()

const targetDate = ref(new Date())
const formattedDate = computed(() => dayjs(targetDate.value).format('YYYY-MM-DD'))
const queryKey = computed(() => ['timer-week', formattedDate.value])

const { data: weekData, isLoading, isError, error, refetch } = useQuery({
  queryKey: queryKey,
  queryFn: async () => {
    const tz = Intl.DateTimeFormat().resolvedOptions().timeZone
    const res = await api.get<TimerWeekResponse>('/timer/week', {
      params: { date: formattedDate.value, tz }
    })
    return res.data
  },
  select: (data) => {
    const cloned = JSON.parse(JSON.stringify(data)) as TimerWeekResponse
    let weekTotal = 0

    cloned.days.forEach(day => {
      let dayTotal = 0
      day.groups.forEach(group => {
        // Убираем запись, если она сейчас выполняется
        group.entries = group.entries.filter(e => e.endTime !== null && !e.isRunning)

        // Обогащаем записи метаданными группы
        group.entries.forEach(entry => {
          if (entry.projectId === undefined || entry.projectId === null) entry.projectId = group.projectId
          if (!entry.projectName) entry.projectName = group.projectName
          if (!entry.clientId) entry.clientId = group.clientId
          if (!entry.clientName) entry.clientName = group.clientName
          if (!entry.clientColor) entry.clientColor = group.clientColor
          if (entry.isProjectArchived === undefined) entry.isProjectArchived = group.isProjectArchived
          if (!entry.tags || entry.tags.length === 0) entry.tags = group.tags || []
        })

        // Пересчитываем время
        const gTotal = group.entries.reduce((sum, e) => sum + (e.durationSeconds || e.duration || 0), 0)
        group.totalDurationSeconds = gTotal
        dayTotal += gTotal
      })

      // Удаляем пустые группы
      day.groups = day.groups.filter(g => g.entries.length > 0)
      day.totalDurationSeconds = dayTotal
      weekTotal += dayTotal
    })

    cloned.weekTotalDurationSeconds = weekTotal
    return cloned
  },
  staleTime: 0,
  refetchOnMount: 'always'
})

const allEntries = computed(() => flattenWeek(weekData.value))

const recentTasks = computed<SuggestedTask[]>(() => {
  const taskMap = new Map<string, SuggestedTask>()

  allEntries.value.forEach(entry => {
    const desc = (entry.description || '').trim()
    if (!desc) return

    const lowerDesc = desc.toLowerCase()

    // Сохраняем задачу только если такого текста еще нет
    if (!taskMap.has(lowerDesc)) {
      taskMap.set(lowerDesc, {
        rawDescription: desc,
        projectId: entry.projectId,
        projectName: entry.projectName,
        clientId: entry.clientId,
        clientName: entry.clientName,
        clientColor: entry.clientColor,
        tagIds: (entry.tags || []).map(t => t.id),
        tags: entry.tags || [],
      })
    }
  })

  return Array.from(taskMap.values())
})

provide('recentTasks', recentTasks)

const updateEntryMutation = useMutation({
  mutationFn: ({ id, data }: { id: number; data: UpdateTimeEntryRequest }) => api.put(`/timer/${id}`, data),
  onMutate: async ({ id, data }) => {
    await queryClient.cancelQueries({ queryKey: queryKey.value })
    const previousWeek = queryClient.getQueryData<TimerWeekResponse>(queryKey.value)

    queryClient.setQueryData<TimerWeekResponse>(queryKey.value, (old) => {
      if (!old) return old
      const newWeek = JSON.parse(JSON.stringify(old)) as TimerWeekResponse
      newWeek.days.forEach(day => {
        day.groups.forEach(group => {
          group.entries.forEach(entry => {
            if (entry.id === id) {
              if (data.description !== undefined) entry.description = data.description
              if (data.projectId !== undefined) entry.projectId = data.projectId
              if (data.tagIds !== undefined) {
                entry.tags = data.tagIds === null ? [] : data.tagIds.map(tagId => ({ id: tagId }))
              }
            }
          })
        })
      })
      return newWeek
    })
    return { previousWeek }
  },
  onError: (err: unknown, _variables, context) => {
    notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
    refreshAfterApiError(queryClient, err)
    if (context?.previousWeek) queryClient.setQueryData(queryKey.value, context.previousWeek)
  },
  onSettled: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

const deleteEntryMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/timer/${id}`),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] }),
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
    refreshAfterApiError(queryClient, err)
    queryClient.invalidateQueries({ queryKey: ['timer-week'] })
  }
})

const batchUpdateMutation = useMutation({
  mutationFn: (payload: BatchUpdateRequest) => api.patch('/timer/batch-update', payload),
  onMutate: async (payload) => {
    await queryClient.cancelQueries({ queryKey: queryKey.value })
    const previousWeek = queryClient.getQueryData<TimerWeekResponse>(queryKey.value)

    queryClient.setQueryData<TimerWeekResponse>(queryKey.value, (old) => {
      if (!old) return old
      const newWeek = JSON.parse(JSON.stringify(old)) as TimerWeekResponse

      newWeek.days.forEach(day => {
        day.groups.forEach(group => {
          if (group.entries.some(e => payload.ids.includes(e.id))) {
            if (payload.description !== undefined) group.description = payload.description
            if (payload.projectId !== undefined) group.projectId = payload.projectId
            if (payload.tagIds !== undefined) {
              group.tags = payload.tagIds === null ? [] : payload.tagIds.map(id => ({ id }))
            }
          }
          group.entries.forEach(entry => {
            if (payload.ids.includes(entry.id)) {
              if (payload.description !== undefined) entry.description = payload.description
              if (payload.projectId !== undefined) entry.projectId = payload.projectId
              if (payload.tagIds !== undefined) {
                entry.tags = payload.tagIds === null ? [] : payload.tagIds.map(id => ({ id }))
              }
            }
          })
        })
      })
      return newWeek
    })
    return { previousWeek }
  },
  onError: (err: unknown, _variables, context) => {
    notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
    refreshAfterApiError(queryClient, err)
    if (context?.previousWeek) queryClient.setQueryData(queryKey.value, context.previousWeek)
  },
  onSettled: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] })
})

const batchDeleteMutation = useMutation({
  mutationFn: (payload: BatchDeleteRequest) => api.post('/timer/batch-delete', payload),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['timer-week'] }),
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
    refreshAfterApiError(queryClient, err)
    queryClient.invalidateQueries({ queryKey: ['timer-week'] })
  }
})

function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) { updateEntryMutation.mutate({ id, data }) }

function handleDeleteEntry(entry: TimeEntryResponse) { deleteEntryMutation.mutate(entry.id) }

function handleDeleteGroup(group: TimerEntryGroupDto) { batchDeleteMutation.mutate(
  { ids: group.entries.map(i => i.id) }
) }

function handleUpdateGroupProject({ group, projectId }:
{ group: TimerEntryGroupDto;
  projectId: number | null }
) {
  batchUpdateMutation.mutate(
    { ids: group.entries.map(i => i.id), projectId: projectId ??
       undefined, clearProject: projectId === null
    })
}

function handleUpdateGroupTags({ group, tagIds }:
{ group: TimerEntryGroupDto; tagIds: number[] })
{ batchUpdateMutation.mutate({ ids: group.entries.map(i => i.id), tagIds })
}

function handleUpdateGroupDescription({ group, description }:
{ group: TimerEntryGroupDto; description: string | null })
{ batchUpdateMutation.mutate({ ids: group.entries.map(i => i.id), description: description || '' }) }

// Задача из истории: описание, проект и теги группы в одном пакетном запросе
function handleUpdateGroupTask({ group, task }: { group: TimerEntryGroupDto; task: SuggestedTask }) {
  batchUpdateMutation.mutate({
    ids: group.entries.map(i => i.id),
    description: task.rawDescription || '',
    projectId: task.projectId ?? undefined,
    clearProject: task.projectId === null,
    tagIds: task.tagIds
  })
}

async function handleContinue(entry: TimeEntryResponse) {
  if (timer.isRunning) await timer.stop()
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
    refreshAfterApiError(queryClient, err)
  }
}

onMounted(() => { timer.checkActiveTimer() })

// Пока вкладка была в фоне, таймер могли остановить в другом месте: сверяемся с сервером при возврате
useEventListener(document, 'visibilitychange', () => {
  if (document.visibilityState === 'visible') timer.checkActiveTimer()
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

    <HistorySection
      :week-summary="weekData"
      :is-loading="isLoading"
      :error="isError && !weekData"
      :denied="isError && !weekData && getApiErrorStatus(error) === 403"
      @retry="refetch()"
      :target-date="targetDate"
      @update="handleUpdateEntry"
      @delete-entry="handleDeleteEntry"
      @delete-group="handleDeleteGroup"
      @continue="handleContinue"
      @update-group-project="handleUpdateGroupProject"
      @update-group-tags="handleUpdateGroupTags"
      @update-group-description="handleUpdateGroupDescription"
      @update-group-task="handleUpdateGroupTask"
      @change-date="targetDate = $event"
    />
  </div>
</template>

<style scoped>
.tracker-view { display: flex; flex-direction: column; gap: var(--space-4); flex: 1; }
.tracker-header { width: 100%; }
</style>
