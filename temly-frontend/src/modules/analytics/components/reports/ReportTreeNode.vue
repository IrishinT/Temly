<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import type { ReportTreeNodeDto, ReportDimension } from '../../types'
import type { TimeEntryResponse } from '@/modules/tracker/types'
import BaseButton from '@/common/components/BaseButton.vue'

const props = withDefaults(
  defineProps<{
    node: ReportTreeNodeDto
    level?: number
    expandAllTrigger?: number
    collapseAllTrigger?: number
  }>(),
  {
    level: 0
  }
)

const { t } = useI18n()
const isExpanded = ref(false)

const hasChildren = computed(() => Boolean(props.node.children && props.node.children.length > 0))
const rawEntries = computed<TimeEntryResponse[]>(() => {
  return props.node.entries || []
})

const hasEntries = computed(() => rawEntries.value.length > 0)
const isExpandable = computed(() => hasChildren.value || hasEntries.value)

const formattedDuration = computed(() => formatDurationClock(props.node.totalDurationSeconds))
const treeIndent = (depth: number) => `${depth * 22 + 12}px`

watch(
  () => props.expandAllTrigger,
  (val) => {
    if (val && val > 0) isExpanded.value = true
  }
)
watch(
  () => props.collapseAllTrigger,
  (val) => {
    if (val && val > 0) isExpanded.value = false
  }
)

const DIMENSION_ICONS: Record<ReportDimension, string> = {
  CLIENT: 'mdi-briefcase-outline',
  PROJECT: 'mdi-folder-outline',
  USER: 'mdi-account-outline',
  DATE: 'mdi-calendar-outline',
  DESCRIPTION: 'mdi-text-box-outline'
}

const displayLabel = computed(() => {
  if (props.node.label) return props.node.label
  if (props.node.dimension === 'CLIENT') return t('reports.summary.noClient')
  if (props.node.dimension === 'PROJECT') return t('reports.summary.noProject')
  if (props.node.dimension === 'DESCRIPTION') return t('reports.summary.noDescription')
  return '—'
})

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
    <div
      class="tree-node-row d-flex align-center justify-space-between px-3 py-1"
      :class="{ 'cursor-pointer': isExpandable, 'is-root': level === 0 }"
      :style="{ paddingLeft: treeIndent(level) }"
      @click="isExpandable && (isExpanded = !isExpanded)"
    >
      <div class="d-flex align-center ga-2 min-w-0 flex-grow-1 pr-3">
        <template v-if="isExpandable">
          <v-tooltip :text="t('tracker.expandCollapse')">
            <template #activator="{ props: tooltipProps }">
              <BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-chevron-right" :aria-label="t('tracker.expandCollapse')" class="expand-icon-btn flex-shrink-0" :aria-expanded="isExpanded" :class="{ 'is-open': isExpanded }" @click.stop="isExpanded = !isExpanded" />
            </template>
          </v-tooltip>
        </template>
        <span v-else class="expand-placeholder flex-shrink-0"></span>

        <v-icon
          :icon="DIMENSION_ICONS[node.dimension]"
          size="18"
          class="flex-shrink-0"
          :class="level === 0 ? 'text-primary' : 'text-medium-emphasis'"
        />

        <span class="node-label text-truncate" :class="{ 'node-label--root': level === 0 }">
          {{ displayLabel }}
        </span>

        <span v-if="node.entriesCount > 1" class="text-medium-emphasis flex-shrink-0 ui-type-work-body">
          ({{ node.entriesCount }})
        </span>
      </div>

      <div class="d-flex align-center ga-4 flex-shrink-0">
        <div class="percentage-wrapper d-none d-sm-flex align-center ga-2">
          <v-progress-linear :model-value="node.percentage" color="primary" height="5" rounded class="percentage-bar" />
          <span class="percentage-text">{{ Math.round(node.percentage) }}%</span>
        </div>
        <span class="node-duration">{{ formattedDuration }}</span>
      </div>
    </div>

    <!-- v-show для раскрытия вложенных уровней -->
    <v-expand-transition>
      <div v-show="hasChildren && isExpanded" class="node-children">
        <ReportTreeNode
          v-for="child in node.children"
          :key="String(child.id ?? '') + String(child.label ?? '') + child.dimension"
          :node="child"
          :level="level + 1"

          :expand-all-trigger="expandAllTrigger"
          :collapse-all-trigger="collapseAllTrigger"
        />
      </div>
    </v-expand-transition>

    <v-expand-transition>
      <div v-show="hasEntries && isExpanded" class="node-entries d-flex flex-column ga-1 my-1">
        <div
          v-for="entry in rawEntries"
          :key="entry.id"
          class="entry-leaf-row d-flex align-center justify-space-between px-3 py-1"
          :style="{ paddingLeft: treeIndent(level + 1) }"
        >
          <div class="d-flex align-center ga-2 min-w-0 flex-grow-1 pr-3">
            <span class="expand-placeholder flex-shrink-0" aria-hidden="true"></span>
            <v-icon icon="mdi-calendar-clock" size="16" class="text-medium-emphasis flex-shrink-0" />

            <div class="d-flex align-center flex-shrink-0 font-mono text-medium-emphasis ui-type-work-body">
              <span>{{ getEntryTimeInfo(entry.startTime, entry.endTime).text }}</span>
              <span v-if="getEntryTimeInfo(entry.startTime, entry.endTime).daysDiff > 0" class="next-day-badge ml-1" :title="t('tracker.nextDayBadge')">
                +{{ getEntryTimeInfo(entry.startTime, entry.endTime).daysDiff }}
              </span>
            </div>

          </div>

          <div class="d-flex align-center flex-shrink-0">
            <span class="entry-duration font-weight-medium font-mono">
              {{ formatDurationClock(entry.durationSeconds ?? entry.duration) }}
            </span>
          </div>
        </div>
      </div>
    </v-expand-transition>
  </div>
</template>

<style scoped>
.tree-node-row {
  height: var(--list-row-height);
  border-bottom: 1px solid color-mix(in srgb, var(--border) 55%, transparent);
  border-radius: var(--radius-control);
}
.tree-node-row.is-root { background: color-mix(in srgb, var(--surface-elevated) 35%, transparent); }
.tree-node-row:hover, .entry-leaf-row:hover { background: var(--surface-hover-overlay); }
.expand-icon-btn { transition: transform var(--motion-standard) ease; }
.expand-icon-btn.is-open { transform: rotate(90deg); }
.expand-placeholder { width: 32px; }
.node-label { color: var(--text-primary); font-size: var(--type-body-size); font-weight: 500; line-height: 1.4; }
.node-label--root { font-weight: 600; }
.percentage-wrapper { width: 116px; }
.percentage-bar { width: 64px; }
.percentage-text, .node-duration, .entry-duration { text-align: right; font-variant-numeric: tabular-nums; white-space: nowrap; }
.percentage-text { min-width: 44px; color: var(--text-secondary); }
.node-duration { min-width: 80px; color: var(--text-primary); font-size: var(--type-control-size); font-weight: 600; }
.entry-leaf-row { height: var(--list-row-height); }
.next-day-badge { font-size: var(--type-secondary-size); color: var(--primary); }
.entry-duration { min-width: 75px; color: var(--text-secondary); font-size: var(--type-control-size); }
.min-w-0 { min-width: 0; }
</style>
