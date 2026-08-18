<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { useTimerStore } from '@/stores/timer'
import { useDebounceFn } from '@vueuse/core'
import type { ProjectResponse } from '@/types/api'

const props = defineProps<{
  projects: ProjectResponse[]
}>()

const emit = defineEmits<{
  (e: 'timer-stopped'): void
}>()

const timer = useTimerStore()
const description = ref('')
const selectedProjectId = ref<number | null>(null)

// Запоминаем ID последней инициализированной записи, чтобы не затирать ввод пользователя
let initializedEntryId: number | null = null

watch(
  () => timer.activeEntry,
  (active) => {
    if (!active) {
      initializedEntryId = null
      description.value = ''
      selectedProjectId.value = null
      return
    }

    // Подтягиваем данные только при загрузке страницы или смене записи извне
    if (active.id !== 0 && active.id !== initializedEntryId) {
      initializedEntryId = active.id
      description.value = active.description || ''
      selectedProjectId.value = active.projectId
    }
  },
  { immediate: true }
)

// Автосохранение при вводе (500мс)
const autoSaveDescription = useDebounceFn(() => {
  if (timer.isRunning) {
    timer.updateActive({ description: description.value })
  }
}, 500)

function onDescriptionInput() {
  if (timer.isRunning) autoSaveDescription()
}

function onProjectChange() {
  if (timer.isRunning) {
    timer.updateActive({ projectId: selectedProjectId.value })
  }
}

const formattedTime = computed(() => {
  const total = timer.elapsedSeconds
  const hours = Math.floor(total / 3600).toString().padStart(2, '0')
  const minutes = Math.floor((total % 3600) / 60).toString().padStart(2, '0')
  const seconds = (total % 60).toString().padStart(2, '0')
  return `${hours}:${minutes}:${seconds}`
})

async function toggleTimer() {
  if (timer.isRunning) {
    // Принудительно ставим в очередь последние значения инпутов перед остановкой, 
    // чтобы сохранить то, что юзер ввел за миллисекунды до нажатия кнопки
    timer.updateActive({
      description: description.value.trim() || null,
      projectId: selectedProjectId.value
    })
    
    await timer.stop()
    emit('timer-stopped')
  } else {
    try {
      await timer.start({
        description: description.value.trim() || undefined,
        projectId: selectedProjectId.value
      })
    } catch (err) {
      console.error('Ошибка запуска:', err)
    }
  }
}
</script>

<template>
  <v-card class="pa-4 rounded-xl timer-card" elevation="4">
    <v-row align="center">
      
      <!-- Поле задачи -->
      <v-col cols="12" md="5" class="py-1">
        <v-text-field
          v-model="description"
          @input="onDescriptionInput"
          placeholder="Над чем вы работаете?"
          variant="outlined"
          density="comfortable"
          hide-details
          class="dark-field"
        />
      </v-col>

      <!-- Выбор проекта -->
      <v-col cols="12" md="3" class="py-1">
        <v-select
          v-model="selectedProjectId"
          :items="props.projects"
          item-title="name"
          item-value="id"
          placeholder="Без проекта"
          variant="outlined"
          density="comfortable"
          hide-details
          clearable
          @update:modelValue="onProjectChange"
          class="dark-field"
        >
          <template #prepend-inner>
            <v-icon icon="mdi-folder-outline" size="18" class="text-medium-emphasis" />
          </template>
        </v-select>
      </v-col>

      <!-- Таймер и Кнопка -->
      <v-col cols="12" md="4" class="py-1 d-flex align-center justify-space-between justify-md-end actions-wrapper">
        <div class="time-display" :class="{ 'time-running': timer.isRunning }">
          {{ formattedTime }}
        </div>

        <v-btn
          :color="timer.isRunning ? '#ef4444' : '#22c55e'"
          :prepend-icon="timer.isRunning ? 'mdi-stop' : 'mdi-play'"
          size="large"
          elevation="2"
          @click="toggleTimer"
          class="font-weight-bold btn-toggle"
        >
          {{ timer.isRunning ? 'Стоп' : 'Старт' }}
        </v-btn>
      </v-col>

    </v-row>
  </v-card>
</template>

<style scoped>
/* Стили остаются без изменений */
.timer-card {
  background: var(--code-bg) !important;
  border: 1px solid var(--border) !important;
  color: var(--text-h) !important;
}

.dark-field :deep(.v-field) {
  background-color: var(--card-bg) !important;
  border-radius: 10px;
  color: var(--text-h);
}

.dark-field :deep(.v-field__outline) {
  --v-field-border-opacity: 0.15;
}

.actions-wrapper {
  gap: 1.25rem;
  flex-shrink: 0;
}

.time-display {
  font-family: var(--mono);
  font-size: 1.75rem;
  font-weight: 700;
  color: var(--text-h);
  letter-spacing: 0.06em;
  white-space: nowrap;
  transition: color 0.2s ease;
}

.time-running {
  color: var(--accent) !important;
}

.btn-toggle {
  color: white !important;
  border-radius: 10px;
  min-width: 120px;
  flex-shrink: 0;
  text-transform: none;
  font-size: 1rem;
}
</style>