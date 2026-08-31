<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import type { ReportNode, ReportDimension, ReportTimeEntryDto } from '../types'

const props = withDefaults(
  defineProps<{
    node: ReportNode
    level?: number
    expandAllTrigger?: boolean
    collapseAllTrigger?: boolean
  }>(),
  {
    level: 0
  }
)

const { t } = useI18n()
const isExpanded = ref(true)

const hasChildren = computed(() => Boolean(props.node.children && props.node.children.length > 0))
const rawEntries = computed<ReportTimeEntryDto[]>(() => {
  return props.node.entries || (props.node as any).timeEntries || []
})

const hasEntries = computed(() => rawEntries.value.length > 0)
const isExpandable = computed(() => hasChildren.value || hasEntries.value)

const formattedDuration = computed(() => formatDurationClock(props.node.totalDurationSeconds))

watch(() => props.expandAllTrigger, () => { isExpanded.value = true })
watch(() => props.collapseAllTrigger, () => { isExpanded.value = false })

const DIMENSION_ICONS: Record<ReportDimension, string> = {
  PROJECT: 'mdi-folder-outline',
  USER: 'mdi-account-outline',
  DATE: 'mdi-calendar-outline',
  DESCRIPTION: 'mdi-text-box-outline'
}

const displayLabel = computed(() => {
  if (props.node.label) return props.node.label
  if (props.node.dimension === 'PROJECT') return t('reports.summary.noProject')
  if (props.node.dimension === 'DESCRIPTION') return t('reports.summary.noDescription')
  return '—'
})

// Форматирование даты, времени и расчет перехода через полночь (+1)
function getEntryTimeInfo(startTime: string, endTime: string | null) {
  const start = dayjs(startTime)
  const startDateStr = start.format('DD.MM.YYYY')
  const startHour = start.format('HH:mm')

  if (!endTime) {
    return {
      text: `${startDateStr}, ${startHour} – ...`,
      daysDiff: 0
    }
  }

  const end = dayjs(endTime)
  const endHour = end.format('HH:mm')
  const daysDiff = end.startOf('day').diff(start.startOf('day'), 'day')

  return {
    text: `${startDateStr}, ${startHour} – ${endHour}`,
    daysDiff: Math.max(0, daysDiff)
  }
}
</script>

<template>
  <div class="tree-node-wrapper">
    <!-- Строка узла дерева -->
    <div
      class="tree-node-row d-flex align-center justify-space-between px-3 py-2 rounded-lg"
      :class="{ 'cursor-pointer': isExpandable, 'is-root': level === 0 }"
      :style="{ paddingLeft: `${level * 22 + 12}px` }"
      @click="isExpandable && (isExpanded = !isExpanded)"
    >
      <!-- Левая часть: Стрелка, Иконка и Лейбл -->
      <div class="d-flex align-center ga-2 min-w-0 flex-grow-1 pr-3">
        <v-btn
          v-if="isExpandable"
          icon
          variant="text"
          size="x-small"
          class="expand-icon-btn flex-shrink-0"
          :class="{ 'is-open': isExpanded }"
          @click.stop="isExpanded = !isExpanded"
        >
          <v-icon icon="mdi-chevron-right" size="18" />
        </v-btn>
        <span v-else class="expand-placeholder flex-shrink-0"></span>

        <v-icon
          :icon="DIMENSION_ICONS[node.dimension]"
          size="18"
          class="flex-shrink-0"
          :class="level === 0 ? 'text-primary' : 'text-medium-emphasis'"
        />

        <span class="node-label text-truncate font-weight-medium" :class="level === 0 ? 'text-h font-weight-bold' : ''">
          {{ displayLabel }}
        </span>

        <span v-if="node.entriesCount > 1" class="text-caption text-medium-emphasis flex-shrink-0">
          ({{ node.entriesCount }})
        </span>
      </div>

      <!-- Правая часть: Проценты и Время -->
      <div class="d-flex align-center ga-4 flex-shrink-0">
        <div class="percentage-wrapper d-none d-sm-flex align-center ga-2">
          <v-progress-linear
            :model-value="node.percentage"
            color="primary"
            height="5"
            rounded
            class="percentage-bar"
          ></v-progress-linear>
          <span class="text-caption font-weight-medium percentage-text">
            {{ Math.round(node.percentage) }}%
          </span>
        </div>

        <span class="node-duration font-weight-bold">
          {{ formattedDuration }}
        </span>
      </div>
    </div>

    <!-- 1. Вложенные дети -->
    <v-expand-transition>
      <div v-if="hasChildren && isExpanded" class="node-children">
        <ReportTreeNode
          v-for="child in node.children"
          :key="(child.id ?? '') + child.label + child.dimension"
          :node="child"
          :level="level + 1"
          :expand-all-trigger="expandAllTrigger"
          :collapse-all-trigger="collapseAllTrigger"
        />
      </div>
    </v-expand-transition>

    <!-- 2. Конечные карточки времени (Дата, Время, Бейдж перехода через ночь и Длительность) -->
    <v-expand-transition>
      <div v-if="hasEntries && isExpanded" class="node-entries d-flex flex-column ga-1 my-1">
        <div
          v-for="entry in rawEntries"
          :key="entry.id"
          class="entry-leaf-row d-flex align-center justify-space-between px-3 py-2 rounded-lg"
          :style="{ paddingLeft: `${(level + 1) * 22 + 12}px` }"
        >
          <!-- Дата и интервал времени с индикатором +1 -->
          <div class="d-flex align-center ga-2 min-w-0 flex-grow-1 pr-3">
            <v-icon icon="mdi-calendar-clock" size="16" class="text-medium-emphasis flex-shrink-0" />
            
            <div class="d-flex align-center flex-shrink-0 font-mono text-caption text-medium-emphasis">
              <span>{{ getEntryTimeInfo(entry.startTime, entry.endTime).text }}</span>
              
              <!-- Бейдж перехода через полночь -->
              <span
                v-if="getEntryTimeInfo(entry.startTime, entry.endTime).daysDiff > 0"
                class="next-day-badge ml-1"
                :title="t('tracker.nextDayBadge')"
              >
                +{{ getEntryTimeInfo(entry.startTime, entry.endTime).daysDiff }}
              </span>
            </div>

            <!-- Описание задачи (если группировка была не по DESCRIPTION) -->
            <span v-if="node.dimension !== 'DESCRIPTION' && entry.description" class="text-body-2 text-truncate text-medium-emphasis">
              — {{ entry.description }}
            </span>
          </div>

          <!-- Длительность записи -->
          <div class="d-flex align-center flex-shrink-0">
            <span class="entry-duration font-weight-medium font-mono">
              {{ formatDurationClock(entry.duration) }}
            </span>
          </div>
        </div>
      </div>
    </v-expand-transition>
  </div>
</template>

<style scoped>
.tree-node-wrapper {
  position: relative;
}

.tree-node-row {
  transition: background 0.15s ease;
  border-bottom: 1px solid rgba(255, 255, 255, 0.03);
}

.tree-node-row:hover {
  background: rgba(255, 255, 255, 0.04);
}

.tree-node-row.is-root {
  background: rgba(255, 255, 255, 0.02);
  margin-top: 4px;
}

.expand-icon-btn {
  width: 20px !important;
  height: 20px !important;
  color: var(--text) !important;
  transition: transform 0.2s ease;
}

.expand-icon-btn.is-open {
  transform: rotate(90deg);
  color: var(--accent) !important;
}

.expand-placeholder {
  width: 20px;
}

.node-label {
  font-size: 0.95rem;
  color: var(--text-h);
}

.text-primary {
  color: var(--accent) !important;
}

.percentage-wrapper {
  width: 125px;
  flex-shrink: 0;
}

.percentage-bar {
  width: 70px;
  background: rgba(255, 255, 255, 0.08);
}

.percentage-text {
  font-family: var(--mono);
  color: var(--text);
  min-width: 42px;
  text-align: right;
  white-space: nowrap !important;
}

.node-duration {
  font-family: var(--mono);
  font-size: 1rem;
  color: var(--text-h);
  min-width: 80px;
  text-align: right;
}

.entry-leaf-row {
  background: rgba(255, 255, 255, 0.015);
  border-left: 2px solid rgba(var(--v-theme-primary), 0.4);
  transition: background 0.15s ease;
}

.entry-leaf-row:hover {
  background: rgba(255, 255, 255, 0.035);
}

.next-day-badge {
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--accent);
  background: rgba(var(--v-theme-primary), 0.15);
  padding: 1px 4px;
  border-radius: 4px;
  line-height: 1;
}

.entry-duration {
  font-family: var(--mono);
  font-size: 0.9rem;
  color: var(--text);
  min-width: 75px;
  text-align: right;
}

.cursor-pointer {
  cursor: pointer;
}
</style>