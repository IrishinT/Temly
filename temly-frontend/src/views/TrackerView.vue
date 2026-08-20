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
let fetchSeq = 0

// --- Работа с API ---
async function fetchProjects() {
  try {
    const res = await api.get<ProjectResponse[]>('/projects')
    projects.value = res.data
  } catch (err) {
    console.error('Ошибка загрузки проектов:', err)
  }
}

async function fetchEntries(silent = false) {
  if (!silent) isLoading.value = true
  const currentSeq = ++fetchSeq

  try {
    const res = await api.get<Page<TimeEntryResponse>>('/timer?size=500&sort=startTime,desc')
    if (currentSeq === fetchSeq) {
      entries.value = res.data.content
    }
  } catch (err) {
    if (currentSeq === fetchSeq) {
      console.error('Ошибка загрузки истории:', err)
    }
  } finally {
    if (currentSeq === fetchSeq && !silent) {
      isLoading.value = false
    }
  }
}

const pendingEntryUpdates = new Map<number, {
  latestPayload: UpdateTimeEntryRequest
  promise: Promise<void>
}>()

async function queueEntryUpdate(id: number, payload: UpdateTimeEntryRequest) {
  // Мгновенный Optimistic UI
  const target = entries.value.find((e) => e.id === id)
  if (target) {
    if (payload.description !== undefined) target.description = payload.description
    if (payload.projectId !== undefined) {
      target.projectId = payload.projectId
      target.projectName = projects.value.find((p) => p.id === payload.projectId)?.name || null
    }
    if (payload.startTime) target.startTime = payload.startTime
    if (payload.endTime !== undefined) target.endTime = payload.endTime
  }

  // Если для этой записи уже идет запрос — обновляем целевой payload
  const existing = pendingEntryUpdates.get(id)
  if (existing) {
    existing.latestPayload = { ...existing.latestPayload, ...payload }
    return existing.promise
  }

  const queueItem = {
    latestPayload: { ...payload },
    promise: Promise.resolve()
  }

  queueItem.promise = (async () => {
    await Promise.resolve()

    // Цикл гарантирует, что если во время PUT пришло новое изменение — оно будет отправлено следом
    while (true) {
      const payloadToSend = { ...queueItem.latestPayload }
      try {
        await api.put(`/timer/${id}`, payloadToSend)
      } catch (err) {
        console.error(`Ошибка обновления записи ${id}:`, err)
      }

      // Проверяем, не изменился ли payload за время сетевого запроса
      const hasNewer = JSON.stringify(queueItem.latestPayload) !== JSON.stringify(payloadToSend)
      if (!hasNewer) break
    }

    pendingEntryUpdates.delete(id)
    fetchEntries(true) // фоновое подтверждение
  })()

  pendingEntryUpdates.set(id, queueItem)
  return queueItem.promise
}

// --- Обработчики истории ---
async function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  await queueEntryUpdate(id, data)
}

async function handleDeleteEntry(entry: TimeEntryResponse) {
  entries.value = entries.value.filter((e) => e.id !== entry.id)
  try {
    await api.delete(`/timer/${entry.id}`)
    await fetchEntries(true)
  } catch (err) {
    console.error('Ошибка удаления:', err)
    await fetchEntries(true)
  }
}

async function handleDeleteGroup(group: HistoryEntryGroup) {
  const idsToDelete = new Set(group.items.map((i) => i.id))
  entries.value = entries.value.filter((e) => !idsToDelete.has(e.id))
  try {
    await Promise.all(group.items.map((item) => api.delete(`/timer/${item.id}`)))
    await fetchEntries(true)
  } catch (err) {
    console.error('Ошибка удаления группы:', err)
    await fetchEntries(true)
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
  await Promise.all(
    group.items.map((item) =>
      queueEntryUpdate(item.id, {
        description: item.description,
        projectId: projectId,
        startTime: item.startTime,
        endTime: item.endTime
      })
    )
  )
}

async function handleUpdateGroupDescription({ group, description }: { group: HistoryEntryGroup; description: string | null }) {
  await Promise.all(
    group.items.map((item) =>
      queueEntryUpdate(item.id, {
        description: description,
        projectId: item.projectId,
        startTime: item.startTime,
        endTime: item.endTime
      })
    )
  )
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