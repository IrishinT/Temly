<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useTimerStore } from '@/stores/timer'
import { api } from '@/api/client'

import ActiveTimer from '@/components/timer/ActiveTimer.vue'
import HistorySection from '@/components/timer/HistorySection.vue'

import type { ProjectResponse, TimeEntryResponse, Page, UpdateTimeEntryRequest } from '@/types/api'
import type { HistoryEntryGroup } from '@/types/history'

const timer = useTimerStore()
const projects = ref<ProjectResponse[]>([])
const entries = ref<TimeEntryResponse[]>([])
const isLoading = ref(false)

// --- Работа с API ---
async function fetchProjects() {
  try {
    const res = await api.get<ProjectResponse[]>('/projects')
    projects.value = res.data
  } catch (err) {
    console.error('Ошибка загрузки проектов:', err)
  }
}

async function fetchEntries() {
  isLoading.value = true
  try {
    const res = await api.get<Page<TimeEntryResponse>>('/timer?size=500&sort=startTime,desc')
    entries.value = res.data.content
  } catch (err) {
    console.error('Ошибка загрузки истории:', err)
  } finally {
    isLoading.value = false
  }
}

// --- Обработчики истории ---
async function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  try {
    await api.put(`/timer/${id}`, data)
    await fetchEntries()
  } catch (err) {
    console.error('Ошибка обновления:', err)
  }
}

async function handleDeleteEntry(entry: TimeEntryResponse) {
  try {
    await api.delete(`/timer/${entry.id}`)
    await fetchEntries()
  } catch (err) {
    console.error('Ошибка удаления записи:', err)
  }
}

async function handleDeleteGroup(group: HistoryEntryGroup) {
  try {
    await Promise.all(group.items.map((item) => api.delete(`/timer/${item.id}`)))
    await fetchEntries()
  } catch (err) {
    console.error('Ошибка удаления группы:', err)
  }
}

async function handleContinue(entry: TimeEntryResponse) {
  if (timer.isRunning) {
    await timer.stop()
    await fetchEntries()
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

async function handleUpdateGroupProject({ group, projectId }: { group: HistoryEntryGroup; projectId: number | null }) {
  try {
    // Параллельно обновляем проект у каждой записи в группе
    await Promise.all(
      group.items.map((item) =>
        api.put(`/timer/${item.id}`, {
          description: item.description,
          projectId: projectId,
          startTime: item.startTime,
          endTime: item.endTime
        })
      )
    )
    await fetchEntries() // Перезагружаем список
  } catch (err) {
    console.error('Ошибка массового обновления проекта группы:', err)
  }
}

async function handleUpdateGroupDescription({ group, description }: { group: HistoryEntryGroup; description: string | null }) {
  try {
    await Promise.all(
      group.items.map((item) =>
        api.put(`/timer/${item.id}`, {
          description: description,
          projectId: item.projectId,
          startTime: item.startTime,
          endTime: item.endTime
        })
      )
    )
    await fetchEntries()
  } catch (err) {
    console.error('Ошибка массового обновления описания группы:', err)
  }
}

onMounted(() => {
  timer.checkActiveTimer()
  fetchProjects()
  fetchEntries()
})
</script>

<template>
  <div class="tracker-view">
    <header class="tracker-header">
      <ActiveTimer 
        :projects="projects" 
        @timer-stopped="fetchEntries" 
      />
    </header>

    <main>
      <HistorySection 
        :entries="entries"
        :projects="projects"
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