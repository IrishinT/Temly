<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useProjectColors } from '@/modules/dashboard/composables/useProjectColors'
import { useLiveTicker } from '../composables/useLiveTicker'
import type { LiveMemberDto } from '../types'

const props = defineProps<{
  member: LiveMemberDto
}>()

const { t } = useI18n()
const { getProjectColor } = useProjectColors()
const ticker = useLiveTicker()

// Вычисляем, сколько секунд натикало с момента старта активного таймера
const currentSessionSeconds = computed(() => {
  if (!props.member.isActive || !props.member.currentTimer) return 0
  return ticker.getElapsedSeconds(props.member.currentTimer.startTime)
})

// Суммарное время за сегодня
const totalToday = computed(() => {
  return props.member.todayTrackedSeconds + currentSessionSeconds.value
})

const getInitials = (email: string) => email.substring(0, 2).toUpperCase()
const roleLabel = computed(() => props.member.role)

// Форматирование диапазона 12:00 - 13:45
function formatTimeRange(endIso: string, durationSeconds: number) {
  const end = dayjs(endIso)
  const start = end.subtract(durationSeconds, 'second')
  return `${start.format('HH:mm')} – ${end.format('HH:mm')}`
}

// Извлекаем общие данные для унификации колонок
const currentProject = computed(() => {
  if (props.member.isActive && props.member.currentTimer) {
    return {
      id: props.member.currentTimer.projectId,
      name: props.member.currentTimer.projectName
    }
  }
  if (props.member.lastCompletedEntry) {
    return {
      id: props.member.lastCompletedEntry.projectId,
      name: props.member.lastCompletedEntry.projectName
    }
  }
  return null
})

const currentDescription = computed(() => {
  if (props.member.isActive && props.member.currentTimer) {
    return props.member.currentTimer.description
  }
  if (props.member.lastCompletedEntry) {
    return props.member.lastCompletedEntry.description
  }
  return null
})

function formatAgo(endTimeIso: string) {
  const ago = ticker.getAgoData(endTimeIso)
  if (ago.type === 'justNow') return t('live.pausedJustNow')
  if (ago.type === 'minutes') return t('live.pausedMinutes', { m: ago.m })
  if (ago.type === 'hours') return t('live.pausedHours', { h: ago.h, m: ago.m })
  return t('live.pausedDays', { d: ago.d })
}

</script>

<template>
  <v-card variant="flat" class="live-member-row pa-3 px-4 rounded-xl mb-2">
    <!-- 1. Статус -->
    <div class="status-indicator" :class="{ 'is-active': member.isActive }">
      <span class="dot"></span>
    </div>

    <!-- 2. Пользователь -->
    <div class="user-info d-flex align-center ga-3 min-w-0">
      <v-avatar :color="member.isActive || member.lastCompletedEntry ? 'var(--accent-bg)' : 'rgba(255,255,255,0.05)'" size="36" class="flex-shrink-0">
        <span class="text-caption font-weight-bold" :class="member.isActive || member.lastCompletedEntry ? 'text-primary' : 'text-medium-emphasis'">
          {{ getInitials(member.email) }}
        </span>
      </v-avatar>
      <div class="min-w-0">
        <div class="text-body-2 font-weight-medium text-truncate" :class="{ 'text-medium-emphasis': !member.isActive && !member.lastCompletedEntry }">
          {{ member.email }}
        </div>
        <div class="text-caption text-medium-emphasis text-uppercase font-weight-bold" style="font-size: 0.65rem !important;">
          {{ roleLabel }}
        </div>
      </div>
    </div>

    <!-- 3. Проект -->
    <div class="project-info min-w-0 d-flex align-center">
      <div v-if="currentProject" class="project-badge" :style="{ borderColor: getProjectColor(currentProject.id) }">
        <div class="project-dot" :style="{ backgroundColor: getProjectColor(currentProject.id) }"></div>
        <span class="text-caption text-truncate" style="max-width: 130px;" :class="{'opacity-70': !member.isActive}">
          {{ currentProject.name || t('live.noProject') }}
        </span>
      </div>
      <div v-else class="text-caption text-medium-emphasis opacity-50">—</div>
    </div>

    <!-- 4. Описание задачи -->
    <div class="desc-info min-w-0 d-flex align-center">
      <template v-if="member.isActive || member.lastCompletedEntry">
        <span class="text-body-2 font-weight-medium text-truncate" :class="member.isActive ? 'text-h' : 'text-medium-emphasis'">
          {{ currentDescription || t('tracker.noDescription') }}
        </span>
      </template>
      <template v-else>
        <span class="text-caption text-medium-emphasis opacity-50 d-flex align-center ga-2">
          <v-icon icon="mdi-sleep" size="16" />
          {{ t('live.noActivityToday') }}
        </span>
      </template>
    </div>

    <!-- 5. Таймер или Диапазон времени (когда закончил) -->
    <div class="time-info min-w-0 d-flex flex-column align-end justify-center">
      <!-- Активный таймер -->
      <template v-if="member.isActive">
        <div class="d-flex align-center justify-end">
          <v-icon icon="mdi-play" size="16" color="#22c55e" class="mr-1" />
          <span class="text-body-1 font-weight-bold font-mono text-active">
            {{ ticker.formatSeconds(currentSessionSeconds) }}
          </span>
        </div>
      </template>

      <!-- На паузе (завершенная задача) -->
      <template v-else-if="member.lastCompletedEntry">
        <div class="text-body-2 font-mono text-medium-emphasis">
          {{ formatTimeRange(member.lastCompletedEntry.endTime, member.lastCompletedEntry.durationSeconds) }}
        </div>
        <div class="text-caption text-medium-emphasis opacity-70 d-flex align-center ga-1 mt-1 text-truncate">
          <v-icon icon="mdi-pause-circle-outline" size="14" />
          {{ formatAgo(member.lastCompletedEntry.endTime) }}
        </div>
      </template>
      
      <template v-else>
        <span class="text-medium-emphasis opacity-50">—</span>
      </template>
    </div>

    <!-- 6. Общее время за сегодня -->
    <div class="today-total d-flex flex-column align-end justify-center min-w-0">
      <div class="text-caption text-medium-emphasis">{{ t('live.todayTracked') }}</div>
      <div class="text-body-1 font-weight-bold font-mono text-h">
        {{ ticker.formatSeconds(totalToday) }}
      </div>
    </div>
  </v-card>
</template>

<style scoped>
/* Строгая сетка на 6 колонок */
.live-member-row {
  display: grid;
  grid-template-columns: 32px 240px 180px 1fr 160px 90px;
  align-items: center;
  gap: 1.25rem;
  background: var(--card-bg) !important;
  border: 1px solid var(--border);
  transition: border-color 0.2s ease;
}

.live-member-row:hover {
  border-color: rgba(255, 255, 255, 0.2);
}

.min-w-0 { min-width: 0; }
.text-h { color: var(--text-h); }
.text-primary { color: var(--accent); }
.text-active { color: #22c55e; }
.font-mono { font-family: var(--mono); }
.opacity-70 { opacity: 0.7; }
.opacity-50 { opacity: 0.5; }

/* Анимация индикатора */
.status-indicator {
  display: flex;
  align-items: center;
  justify-content: center;
}
.status-indicator .dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background-color: rgba(255, 255, 255, 0.15);
}
.status-indicator.is-active .dot {
  background-color: #22c55e;
  box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7);
  animation: pulse-green-dot 2s infinite;
}

@keyframes pulse-green-dot {
  0% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(34, 197, 94, 0.7); }
  70% { transform: scale(1); box-shadow: 0 0 0 6px rgba(34, 197, 94, 0); }
  100% { transform: scale(0.95); box-shadow: 0 0 0 0 rgba(34, 197, 94, 0); }
}

/* Бейдж проекта */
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

/* Адаптивность для небольших экранов */
@media (max-width: 1024px) {
  .live-member-row {
    grid-template-columns: 1fr;
    gap: 0.5rem;
    padding-bottom: 1rem !important;
  }
  .time-info, .today-total {
    align-items: flex-start;
  }
}
</style>