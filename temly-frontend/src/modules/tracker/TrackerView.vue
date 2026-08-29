<script setup lang="ts">
import { onMounted, computed } from 'vue'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { api } from '@/common/api/client'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'

import ActiveTimer from './components/ActiveTimer.vue'
import HistorySection from './components/HistorySection.vue'

import type { Page } from '@/common/types/api'
import type { TimeEntryResponse, UpdateTimeEntryRequest, HistoryEntryGroup } from '@/modules/tracker/types'

const timer = useTimerStore()
const queryClient = useQueryClient()

const { data: entriesData, isLoading } = useQuery({
  queryKey: ['time-entries'],
  queryFn: async () => {
    const res = await api.get<Page<TimeEntryResponse>>('/timer?size=500&sort=startTime,desc')
    return res.data.content
  }
})

const entries = computed(() => entriesData.value || [])

// Оптимистичное обновление записи
const updateEntryMutation = useMutation({
  mutationFn: ({ id, data }: { id: number; data: UpdateTimeEntryRequest }) => 
    api.put(`/timer/${id}`, data),
  
  // onMutate срабатывает ДО отправки запроса
  onMutate: async ({ id, data }) => {
    // Отменяем текущие загрузки истории, чтобы они не перезаписали наш оптимистичный апдейт
    await queryClient.cancelQueries({ queryKey: ['time-entries'] })
    
    // Сохраняем предыдущее состояние (для отката при ошибке)
    const previousEntries = queryClient.getQueryData<TimeEntryResponse[]>(['time-entries'])
    
    // Мгновенно обновляем кэш, чтобы UI отреагировал без задержек
    if (previousEntries) {
      queryClient.setQueryData<TimeEntryResponse[]>(['time-entries'], (old) => {
        if (!old) return []
        return old.map(entry => 
          entry.id === id ? { ...entry, ...data } : entry
        )
      })
    }
    
    return { previousEntries }
  },
  // В случае ошибки возвращаем старые данные
  onError: (err, variables, context) => {
    if (context?.previousEntries) {
      queryClient.setQueryData(['time-entries'], context.previousEntries)
    }
  },
  // В конце (успех или ошибка) всегда синхронизируем данные с сервером
  onSettled: () => {
    queryClient.invalidateQueries({ queryKey: ['time-entries'] })
  }
})

// Удаление одной записи
const deleteEntryMutation = useMutation({
  mutationFn: (id: number) => api.delete(`/timer/${id}`),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['time-entries'] })
})

// Удаление группы
const deleteGroupMutation = useMutation({
  mutationFn: (ids: number[]) => Promise.all(ids.map(id => api.delete(`/timer/${id}`))),
  onSuccess: () => queryClient.invalidateQueries({ queryKey: ['time-entries'] })
})

function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  updateEntryMutation.mutate({ id, data })
}

function handleDeleteEntry(entry: TimeEntryResponse) {
  deleteEntryMutation.mutate(entry.id)
}

function handleDeleteGroup(group: HistoryEntryGroup) {
  deleteGroupMutation.mutate(group.items.map(i => i.id))
}

function handleUpdateGroupProject({ group, projectId }: { group: HistoryEntryGroup; projectId: number | null }) {
  group.items.forEach(item => {
    updateEntryMutation.mutate({ id: item.id, data: { projectId, startTime: item.startTime, endTime: item.endTime } })
  })
}

function handleUpdateGroupDescription({ group, description }: { group: HistoryEntryGroup; description: string | null }) {
  group.items.forEach(item => {
    updateEntryMutation.mutate({ id: item.id, data: { description, projectId: item.projectId, startTime: item.startTime, endTime: item.endTime } })
  })
}

async function handleContinue(entry: TimeEntryResponse) {
  if (timer.isRunning) {
    await timer.stop()
    // Инвалидируем историю, чтобы завершенный таймер появился в списке
    queryClient.invalidateQueries({ queryKey: ['time-entries'] })
  }
  
  try {
    await timer.start({
      description: entry.description || undefined,
      projectId: entry.projectId || null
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
        :all-entries="entries"
        @timer-stopped="() => queryClient.invalidateQueries({ queryKey: ['time-entries'] })"
        @entry-created="() => queryClient.invalidateQueries({ queryKey: ['time-entries'] })"
      />
    </header>

    <main>
      <HistorySection 
        :entries="entries"
        :is-loading="isLoading"
        @update="handleUpdateEntry"
        @delete-entry="handleDeleteEntry"
        @delete-group="handleDeleteGroup"
        @continue="handleContinue"
        @update-group-project="handleUpdateGroupProject"
        @update-group-description="handleUpdateGroupDescription"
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