<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import dayjs from 'dayjs'
import { useTimerStore } from '@/stores/timer'
import { api } from '@/api/client'
import { buildWeekStructure } from '@/utils/history'

import ActiveTimer from '@/components/timer/ActiveTimer.vue'
import WeekHeader from '@/components/timer/WeekHeader.vue'
import TimeEntryDay from '@/components/timer/TimeEntryDay.vue'

import type { ProjectResponse, TimeEntryResponse, Page, UpdateTimeEntryRequest } from '@/types/api'
import type { HistoryEntryGroup } from '@/types/history'

const timer = useTimerStore()
const projects = ref<ProjectResponse[]>([])
const entries = ref<TimeEntryResponse[]>([])
const isLoading = ref(false)

// Дата для навигации по неделям
const targetDate = ref(new Date())

// Вычисляем структуру недели из загруженных записей
const weekSummary = computed(() => {
  return buildWeekStructure(entries.value, targetDate.value)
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

// Запросы к API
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
    // Получаем достаточное количество записей. В идеале на бэке нужен фильтр по датам,
    // но пока просто тянем большую пачку последних
    const res = await api.get<Page<TimeEntryResponse>>('/timer?size=500&sort=startTime,desc')
    entries.value = res.data.content
  } catch (err) {
    console.error('Ошибка загрузки истории:', err)
  } finally {
    isLoading.value = false
  }
}

// Обработчики действий из компонентов истории
async function handleUpdateEntry({ id, data }: { id: number; data: UpdateTimeEntryRequest }) {
  try {
    await api.put(`/timer/${id}`, data)
    await fetchEntries() // Обновляем список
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
    // Удаляем все записи в группе параллельно
    await Promise.all(group.items.map((item) => api.delete(`/timer/${item.id}`)))
    await fetchEntries()
  } catch (err) {
    console.error('Ошибка удаления группы:', err)
  }
}

async function handleContinue(entry: TimeEntryResponse) {
  // Если таймер уже идет - останавливаем его
  if (timer.isRunning) {
    await timer.stop()
    await fetchEntries()
  }
  
  try {
    await timer.start({
      description: entry.description || undefined,
      projectId: entry.projectId || null
    })
    // Поднимаемся наверх страницы, чтобы увидеть запущенный таймер
    window.scrollTo({ top: 0, behavior: 'smooth' })
  } catch (err) {
    console.error('Ошибка продолжения таймера:', err)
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
      <ActiveTimer :projects="projects" @timer-stopped="fetchEntries" />
    </header>

    <main class="history-section">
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
      <div v-if="isLoading" class="loading-state">Загрузка данных...</div>
      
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
          @update="handleUpdateEntry"
          @delete-entry="handleDeleteEntry"
          @delete-group="handleDeleteGroup"
          @continue="handleContinue"
        />
      </div>
    </main>
  </div>
</template>

<style scoped>
.tracker-view {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.tracker-header {
  position: sticky;
  top: 1rem;
  z-index: 10;
}
.history-section {
  background: var(--bg); /* Сделаем фон чуть чище, так как карточки уже имеют свой фон */
  border-radius: 12px;
}
.days-list {
  display: flex;
  flex-direction: column;
  gap: 1.5rem; /* Отступы между днями */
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