<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import dayjs from 'dayjs'
import isToday from 'dayjs/plugin/isToday'
import isYesterday from 'dayjs/plugin/isYesterday'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { hexToRgba, NO_ENTITY_COLOR } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { useLiveTicker } from '../composables/useLiveTicker'
import type { LiveMemberDto } from '../types'
import type { ProjectResponse } from '@/modules/projects/types'

dayjs.extend(isToday)
dayjs.extend(isYesterday)

const props = defineProps<{
  member: LiveMemberDto
  displayName: string
  projects?: ProjectResponse[]
  uiKitDemo?: boolean
}>()

const { t } = useI18n()
const ticker = useLiveTicker()
const workspaceStore = useWorkspaceStore()
const getEntityColor = useEntityColor()

// Получаем кэшированный список проектов для извлечения цвета клиента
const { data: loadedProjects } = useQuery({
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects?includeArchived=true')
    return res.data
  },
  enabled: computed(() => props.projects === undefined && !!workspaceStore.activeWorkspaceId)
})
const projects = computed(() => props.projects ?? loadedProjects.value)

function getProjectClientColor(projectId: number | null | undefined): string {
  if (!projectId) return NO_ENTITY_COLOR
  const p = projects.value?.find((item) => item.id === projectId)
  if (p && p.clientColor) {
    return getEntityColor(p.clientColor)
  }
  return NO_ENTITY_COLOR
}

// Вычисляем, сколько секунд натикало с момента старта активного таймера
const currentSessionSeconds = computed(() => {
  if (!props.member.isActive || !props.member.currentTimer) return 0
  return ticker.getElapsedSeconds(props.member.currentTimer.startTime)
})

// Суммарное время за сегодня
const totalToday = computed(() => {
  return props.member.todayTrackedSeconds + currentSessionSeconds.value
})

// const getInitials = (email: string) => email.substring(0, 2).toUpperCase()

// Корректное форматирование диапазона с учетом даты
function formatTimeRange(endIso: string, durationSeconds: number) {
  const end = dayjs(endIso)
  const start = end.subtract(durationSeconds, 'second')
  const timeStr = `${start.format('HH:mm')} – ${end.format('HH:mm')}`

  if (end.isToday()) {
    return timeStr
  }
  if (end.isYesterday()) {
    return `${t('tracker.yesterday')}, ${timeStr}`
  }
  if (end.isSame(dayjs(), 'year')) {
    return `${end.format('D MMM')}, ${timeStr}`
  }
  return `${end.format('D MMM YYYY')}, ${timeStr}`
}

// Корректное форматирование статуса паузы
function formatAgo(endTimeIso: string) {
  const end = dayjs(endTimeIso)
  const now = dayjs()
  const diffSec = Math.max(0, now.diff(end, 'second'))

  if (diffSec < 60) {
    return t('live.pausedJustNow')
  }

  const mins = Math.floor(diffSec / 60)
  if (mins < 60) {
    return t('live.pausedMinutes', { m: mins })
  }

  const hours = Math.floor(mins / 60)
  // Если таймер останавливался сегодня
  if (end.isToday()) {
    return t('live.pausedHours', { h: hours, m: mins % 60 })
  }

  // Если вчера
  if (end.isYesterday()) {
    return `${t('tracker.yesterday')}, ${end.format('HH:mm')}`
  }

  // Если в пределах последних 6 дней
  const days = Math.floor(hours / 24)
  if (days < 7) {
    return t('live.pausedDays', { d: days })
  }

  // Если трекал давно
  if (end.isSame(now, 'year')) {
    return `${end.format('D MMMM, HH:mm')}`
  }
  return `${end.format('D MMMM YYYY, HH:mm')}`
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
</script>

<template>
  <v-card variant="flat" :class="['live-member-row pa-3 px-4 rounded-xl mb-2', props.uiKitDemo && 'ui-kit-live-member-row']">
    <!-- 1. Статус активности (индикатор) -->
    <div class="status-indicator" :class="{ 'is-active': member.isActive }">
      <span class="dot"></span>
    </div>

    <!-- 2. Пользователь -->
    <div class="user-info d-flex align-center ga-3 min-w-0">
      <!--
      <v-avatar :color="member.isActive || member.lastCompletedEntry ? 'var(--ui-kit-selection-bg)' : 'rgba(255,255,255,0.05)'" size="36" class="flex-shrink-0">
        <span class="text-caption font-weight-bold" :class="member.isActive || member.lastCompletedEntry ? 'text-primary' : 'text-medium-emphasis'">
          {{ getInitials(member.email) }}
        </span>
      </v-avatar>
      -->
      <div class="min-w-0">
        <div class="text-body-2 font-weight-medium text-truncate" :class="{ 'text-medium-emphasis': !member.isActive && !member.lastCompletedEntry }">
          {{ displayName }}
        </div>
      </div>
    </div>

    <!-- 3. Проект (с цветом клиента, но без названия клиента) -->
    <div class="project-info min-w-0 d-flex align-center">
      <div
        v-if="currentProject"
        :class="['project-badge', props.uiKitDemo && 'ui-kit-live-project-badge']"
        :style="props.uiKitDemo
          ? { '--ui-kit-entity-color': getProjectClientColor(currentProject.id) }
          : { borderColor: hexToRgba(getProjectClientColor(currentProject.id), 0.35), backgroundColor: hexToRgba(getProjectClientColor(currentProject.id), 0.08) }"
      >
        <div
          class="project-dot"
          :style="{ backgroundColor: getProjectClientColor(currentProject.id) }"
        ></div>
        <span
          class="text-caption text-truncate font-weight-medium"
          style="max-width: 200px;"
          :style="{ color: getProjectClientColor(currentProject.id) }"
          :class="{'opacity-70': !member.isActive}"
        >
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

    <!-- 5. Таймер или точный диапазон последней активности -->
    <div class="time-info min-w-0 d-flex flex-column align-end justify-center">
      <!-- Активный таймер -->
      <template v-if="member.isActive">
        <div class="d-flex align-center justify-end">
          <v-icon icon="mdi-play" size="16" :color="props.uiKitDemo ? 'semantic-success' : '#22c55e'" class="mr-1" />
          <span class="text-body-1 font-weight-bold font-mono text-active">
            {{ ticker.formatSeconds(currentSessionSeconds) }}
          </span>
        </div>
      </template>

      <!-- На паузе (завершенная задача) -->
      <template v-else-if="member.lastCompletedEntry">
        <div class="text-body-2 font-mono text-medium-emphasis text-truncate" style="max-width: 100%;">
          {{ formatTimeRange(member.lastCompletedEntry.endTime, member.lastCompletedEntry.durationSeconds) }}
        </div>
        <div class="text-caption text-medium-emphasis opacity-70 d-flex align-center ga-1 mt-1 text-truncate" style="max-width: 100%;">
          <v-icon icon="mdi-pause-circle-outline" size="14" class="flex-shrink-0" />
          <span class="text-truncate">{{ formatAgo(member.lastCompletedEntry.endTime) }}</span>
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
/* Сетка на 6 колонок: узкая колонка статуса и имени, больше места проекту, 190px под дату */
.live-member-row {
  display: grid;
  grid-template-columns: 14px 180px 240px 1fr 190px 90px;
  align-items: center;
  gap: 1rem;
  background: var(--ui-kit-surface) !important;
  border: 1px solid var(--ui-kit-border);
  transition: border-color 0.2s ease;
}

.live-member-row:hover {
  border-color: rgba(255, 255, 255, 0.2);
}

.min-w-0 { min-width: 0; }
.text-h { color: var(--ui-kit-text-primary); }
.text-primary { color: var(--ui-kit-primary); }
.text-active { color: #22c55e; }
.font-mono { font-family: var(--v-font-body); }
.opacity-70 { opacity: 0.7; }
.opacity-50 { opacity: 0.5; }

/* Анимация индикатора онлайна */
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

/* Бейдж проекта с системным цветом клиента */
.project-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 8px;
  border: 1px solid;
  border-radius: 6px;
}
.project-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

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
