<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useTimerStore } from '@/stores/timer'
import { api } from '@/api/client'
import ActiveTimer from '@/components/timer/ActiveTimer.vue'
import type { ProjectResponse, TimeEntryResponse, Page } from '@/types/api'

const timer = useTimerStore()
const projects = ref<ProjectResponse[]>([])
const entries = ref<TimeEntryResponse[]>([])
const isLoading = ref(false)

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
    const res = await api.get<Page<TimeEntryResponse>>('/timer')
    entries.value = res.data.content
  } catch (err) {
    console.error('Ошибка загрузки истории:', err)
  } finally {
    isLoading.value = false
  }
}

function formatDuration(sec: number | null) {
  if (sec == null) return '-'
  const m = Math.floor(sec / 60)
  const h = Math.floor(m / 60)
  return h > 0 ? `${h}ч ${m % 60}м` : `${m}м ${sec % 60}с`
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
      <div class="section-title">
        <h3>История записей</h3>
      </div>

      <div v-if="isLoading" class="loading-state">Загрузка данных...</div>
      <div v-else-if="entries.length === 0" class="empty-state">
        <p>Записей пока нет. Запустите свой первый таймер выше!</p>
      </div>

      <ul v-else class="entries-list">
        <li v-for="entry in entries" :key="entry.id" class="entry-item">
          <div class="entry-main">
            <span class="entry-desc">{{ entry.description || 'Без описания' }}</span>
            <span v-if="entry.projectName" class="entry-badge">
              {{ entry.projectName }}
            </span>
          </div>
          <div class="entry-meta">
            <span class="entry-time">{{ formatDuration(entry.duration) }}</span>
          </div>
        </li>
      </ul>
    </main>
  </div>
</template>

<style scoped>
.tracker-view {
  display: flex;
  flex-direction: column;
  gap: 2rem;
}
.tracker-header {
  position: sticky;
  top: 1rem;
  z-index: 10;
}
.history-section {
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 1.5rem;
}
.section-title h3 {
  margin: 0 0 1rem 0;
  font-size: 1.25rem;
  color: var(--text-h);
}
.entries-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.entry-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.85rem 1.25rem;
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 8px;
}
.entry-main {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}
.entry-desc {
  font-weight: 500;
  color: var(--text-h);
}
.entry-badge {
  font-size: 0.75rem;
  padding: 0.2rem 0.5rem;
  background: var(--accent-bg);
  color: var(--accent);
  border-radius: 6px;
  font-weight: 600;
}
.entry-time {
  font-family: var(--mono);
  font-weight: 600;
  color: var(--text-h);
}
.empty-state, .loading-state {
  text-align: center;
  padding: 2rem;
  color: var(--text);
}
</style>