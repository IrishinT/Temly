<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useTimerStore } from '@/stores/timer'
import { api } from '@/api/client'
import type { ProjectResponse, TimeEntryResponse, Page } from '@/types/api'

const timer = useTimerStore()
const projects = ref<ProjectResponse[]>([])
const entries = ref<TimeEntryResponse[]>([])

const description = ref('')
const selectedProjectId = ref<number | null>(null)

// Форматирование секунд в HH:MM:SS
const formattedTime = computed(() => {
  const total = timer.elapsedSeconds
  const hours = Math.floor(total / 3600).toString().padStart(2, '0')
  const minutes = Math.floor((total % 3600) / 60).toString().padStart(2, '0')
  const seconds = (total % 60).toString().padStart(2, '0')
  return `${hours}:${minutes}:${seconds}`
})

async function fetchProjects() {
  const res = await api.get<ProjectResponse[]>('/projects')
  projects.value = res.data
}

async function fetchEntries() {
  const res = await api.get<Page<TimeEntryResponse>>('/timer')
  entries.value = res.data.content
}

async function toggleTimer() {
  if (timer.isRunning) {
    await timer.stop()
    await fetchEntries()
  } else {
    await timer.start({
      description: description.value,
      projectId: selectedProjectId.value
    })
    description.value = ''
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
    <!-- Блок управления таймером -->
    <div class="timer-box">
      <input
        v-model="description"
        :disabled="timer.isRunning"
        type="text"
        placeholder="Над чем вы работаете?"
        class="input-desc"
      />

      <select v-model="selectedProjectId" :disabled="timer.isRunning" class="select-project">
        <option :value="null">Без проекта</option>
        <option v-for="p in projects" :key="p.id" :value="p.id">{{ p.name }}</option>
      </select>

      <div class="time-display">{{ formattedTime }}</div>

      <button
        class="btn-toggle"
        :class="{ 'btn-stop': timer.isRunning, 'btn-start': !timer.isRunning }"
        @click="toggleTimer"
      >
        {{ timer.isRunning ? 'Стоп' : 'Старт' }}
      </button>
    </div>

    <!-- История записей -->
    <div class="history-box">
      <h3>История записей</h3>
      <div v-if="entries.length === 0" class="empty">Записей пока нет</div>
      <ul class="entries-list">
        <li v-for="entry in entries" :key="entry.id" class="entry-item">
          <div>
            <strong>{{ entry.description || 'Без описания' }}</strong>
            <span v-if="entry.projectName" class="badge">{{ entry.projectName }}</span>
          </div>
          <div class="entry-meta">
            <span>{{ formatDuration(entry.duration) }}</span>
          </div>
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.timer-box {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 1.5rem;
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
  margin-bottom: 2rem;
}
.input-desc {
  flex: 2;
  padding: 0.6rem;
  border-radius: 4px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
}
.select-project {
  flex: 1;
  padding: 0.6rem;
  border-radius: 4px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
}
.time-display {
  font-family: var(--mono);
  font-size: 1.5rem;
  font-weight: bold;
}
.btn-toggle {
  padding: 0.6rem 1.4rem;
  border-radius: 4px;
  border: none;
  font-weight: bold;
  cursor: pointer;
  color: white;
}
.btn-start {
  background: #22c55e;
}
.btn-stop {
  background: #ef4444;
}
.history-box {
  background: var(--code-bg);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 1.5rem;
}
.entries-list {
  list-style: none;
  padding: 0;
  margin: 1rem 0 0 0;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
}
.entry-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0.75rem 1rem;
  background: var(--bg);
  border: 1px solid var(--border);
  border-radius: 6px;
}
.badge {
  margin-left: 0.5rem;
  padding: 0.2rem 0.5rem;
  background: var(--accent-bg);
  color: var(--accent);
  border-radius: 4px;
  font-size: 0.8rem;
}
.empty {
  color: var(--text);
  margin-top: 1rem;
}
</style>