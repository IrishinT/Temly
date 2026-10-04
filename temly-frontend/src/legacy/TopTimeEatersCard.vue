<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useProjectColors } from '../composables/useProjectColors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { TopTimeEaterDto } from '../types'

const props = defineProps<{
  eaters: TopTimeEaterDto[]
}>()

const { t } = useI18n()
const { getProjectColor } = useProjectColors()

// Агрегируем дублирующиеся задачи по ключу (описание + проект + исполнитель)
const aggregatedEaters = computed(() => {
  const map = new Map<string, TopTimeEaterDto>()

  for (const item of props.eaters) {
    const key = `${(item.description || '').trim()}:::${item.projectId}:::${item.userId}`
    if (map.has(key)) {
      map.get(key)!.durationSeconds += item.durationSeconds
    } else {
      map.set(key, { ...item })
    }
  }

  // Сортируем по суммарному времени и берем топ-5
  return Array.from(map.values())
    .sort((a, b) => b.durationSeconds - a.durationSeconds)
    .slice(0, 5)
})

const maxSeconds = computed(() => {
  if (aggregatedEaters.value.length === 0) return 0
  return aggregatedEaters.value[0].durationSeconds
})

function getInitials(email: string) {
  return email ? email.substring(0, 2).toUpperCase() : '??'
}
</script>

<template>
  <v-card class="bg-surface border rounded-xl pa-5" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-fire" color="#ef4444" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">Топ-5 объемных задач</h3>
    </div>

    <div v-if="aggregatedEaters.length === 0" class="py-6 text-center text-medium-emphasis">
      Нет данных за выбранный период
    </div>

    <div v-else class="d-flex flex-column ga-4">
      <div v-for="(task, index) in aggregatedEaters" :key="index" class="task-row">
        <!-- Верхняя строка: Место, Название, Время -->
        <div class="d-flex align-center justify-space-between ga-3 mb-1">
          <div class="d-flex align-center ga-3 min-w-0 flex-grow-1">
            <span class="rank-badge" :class="{ 'rank-first': index === 0 }">#{{ index + 1 }}</span>
            <span class="text-body-2 font-weight-medium text-truncate" :title="task.description || 'Без описания'">
              {{ task.description || t('tracker.noDescription') }}
            </span>
          </div>
          <span class="text-body-2 font-weight-bold font-mono flex-shrink-0">
            {{ formatSummaryDuration(task.durationSeconds) }}
          </span>
        </div>

        <!-- Средняя строка: Прогресс-бар -->
        <v-progress-linear
          :model-value="(task.durationSeconds / maxSeconds) * 100"
          :color="index === 0 ? '#ef4444' : 'primary'"
          height="6"
          rounded
          class="mb-2 bg-progress"
        ></v-progress-linear>

        <!-- Нижняя строка: Теги проекта и исполнителя -->
        <div class="d-flex align-center ga-2">
          <!-- Бейдж проекта -->
          <div class="project-badge" :style="{ borderColor: getProjectColor(task.projectId) }">
            <div class="project-dot" :style="{ backgroundColor: getProjectColor(task.projectId) }"></div>
            <span class="text-caption text-truncate" style="max-width: 140px;">
              {{ task.projectName || t('reports.summary.noProject') }}
            </span>
          </div>
          
          <!-- Исполнитель -->
          <div class="d-flex align-center ga-1 text-medium-emphasis" :title="task.userEmail">
            <v-avatar color="var(--card-bg)" size="20" class="border">
              <span class="text-caption font-weight-bold" style="font-size: 0.6rem !important;">
                {{ getInitials(task.userEmail) }}
              </span>
            </v-avatar>
            <span class="text-caption text-truncate" style="max-width: 120px;">
              {{ task.userEmail.split('@')[0] }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.min-w-0 { min-width: 0; }
.font-mono { font-family: var(--mono); }

.rank-badge {
  font-size: 0.75rem;
  font-weight: 800;
  color: var(--text);
  background: rgba(255,255,255,0.05);
  padding: 2px 6px;
  border-radius: 4px;
}
.rank-first {
  color: #ef4444;
  background: rgba(239, 68, 68, 0.15);
}

.bg-progress {
  background: rgba(255,255,255,0.05);
}

.project-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 8px;
  border: 1px solid;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.02);
}
.project-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
</style>