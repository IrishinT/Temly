<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import { hexToRgba } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import type { ReportTreeNodeDto, ReportDimension } from '../../types'
import type { TimeEntryResponse } from '@/modules/tracker/types'
import UiKitButton from '@/common/components/UiKitButton.vue'

const props = withDefaults(
  defineProps<{
    node: ReportTreeNodeDto
    level?: number
    uiKitDemo?: boolean
    expandAllTrigger?: number
    collapseAllTrigger?: number
  }>(),
  {
    level: 0
  }
)

const { t } = useI18n()
const getEntityColor = useEntityColor()
const isExpanded = ref(false)

const hasChildren = computed(() => Boolean(props.node.children && props.node.children.length > 0))
const rawEntries = computed<TimeEntryResponse[]>(() => {
  return props.node.entries || []
})

const hasEntries = computed(() => rawEntries.value.length > 0)
const isExpandable = computed(() => hasChildren.value || hasEntries.value)

const formattedDuration = computed(() => formatDurationClock(props.node.totalDurationSeconds))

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
      class="tree-node-row d-flex align-center justify-space-between px-3 py-2 rounded-lg"
      :class="{ 'cursor-pointer': isExpandable, 'is-root': level === 0 }"
      :style="{ paddingLeft: `${level * 22 + 12}px` }"
      @click="isExpandable && (isExpanded = !isExpanded)"
    >
      <div class="d-flex align-center ga-2 min-w-0 flex-grow-1 pr-3">
        <template v-if="isExpandable">
          <v-tooltip v-if="props.uiKitDemo" :text="t('tracker.expandCollapse')">
            <template #activator="{ props: tooltipProps }">
              <UiKitButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-chevron-right" :aria-label="t('tracker.expandCollapse')" class="expand-icon-btn flex-shrink-0" :class="{ 'is-open': isExpanded }" @click.stop="isExpanded = !isExpanded" />
            </template>
          </v-tooltip>
          <v-btn v-else icon variant="text" size="x-small" class="expand-icon-btn flex-shrink-0" :class="{ 'is-open': isExpanded }" @click.stop="isExpanded = !isExpanded">
            <v-icon icon="mdi-chevron-right" size="18" />
          </v-btn>
        </template>
        <span v-else class="expand-placeholder flex-shrink-0"></span>

        <v-icon
          :icon="DIMENSION_ICONS[node.dimension]"
          size="18"
          class="flex-shrink-0"
          :class="level === 0 ? 'text-primary' : 'text-medium-emphasis'"
        />

        <span class="node-label text-truncate font-weight-medium" :class="props.uiKitDemo ? (level === 0 ? 'ui-type-section-heading' : 'ui-type-card-title') : (level === 0 ? 'text-h font-weight-bold' : '')">
          {{ displayLabel }}
        </span>

        <span v-if="node.entriesCount > 1" class="text-medium-emphasis flex-shrink-0" :class="props.uiKitDemo ? 'ui-type-work-body' : 'text-caption'">
          ({{ node.entriesCount }})
        </span>
      </div>

      <div class="d-flex align-center ga-4 flex-shrink-0">
        <div class="percentage-wrapper d-none d-sm-flex align-center ga-2">
          <v-progress-linear :model-value="node.percentage" color="primary" height="5" rounded class="percentage-bar" />
          <span class="percentage-text" :class="props.uiKitDemo ? 'ui-type-menu' : 'text-caption font-weight-medium'">{{ Math.round(node.percentage) }}%</span>
        </div>
        <span class="node-duration" :class="props.uiKitDemo ? 'ui-type-card-title' : 'font-weight-bold'">{{ formattedDuration }}</span>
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
          :ui-kit-demo="props.uiKitDemo"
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
          class="entry-leaf-row d-flex align-center justify-space-between px-3 py-2 rounded-lg"
          :style="{ paddingLeft: `${(level + 1) * 22 + 12}px` }"
        >
          <div class="d-flex align-center ga-2 min-w-0 flex-grow-1 pr-3">
            <v-icon icon="mdi-calendar-clock" size="16" class="text-medium-emphasis flex-shrink-0" />

            <div class="d-flex align-center flex-shrink-0 font-mono text-medium-emphasis" :class="props.uiKitDemo ? 'ui-type-work-body' : 'text-caption'">
              <span>{{ getEntryTimeInfo(entry.startTime, entry.endTime).text }}</span>
              <span v-if="getEntryTimeInfo(entry.startTime, entry.endTime).daysDiff > 0" class="next-day-badge ml-1" :title="t('tracker.nextDayBadge')">
                +{{ getEntryTimeInfo(entry.startTime, entry.endTime).daysDiff }}
              </span>
            </div>

            <div v-if="entry.tags?.length" class="d-flex align-center ga-1 ml-2 flex-nowrap min-w-0">
              <span
                v-for="tag in entry.tags.slice(0, 3)"
                :key="tag.id"
                class="entry-tag-badge ui-kit-entity-tag text-truncate"
                :class="props.uiKitDemo && 'ui-type-work-body'"
                :title="tag.name"
                :style="{
                  color: getEntityColor(tag.color),
                  backgroundColor: hexToRgba(getEntityColor(tag.color), 0.15)
                }"
              >
                {{ tag.name }}
              </span>

              <span
                v-if="entry.tags.length > 3"
                class="entry-tag-badge entry-tag-more flex-shrink-0"
                :title="entry.tags.slice(3).map(t => t.name).join(', ')"
              >
                +{{ entry.tags.length - 3 }}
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
.tree-node-wrapper { position: relative; }
.tree-node-row { transition: background 0.15s ease; border-bottom: 1px solid rgba(255, 255, 255, 0.03); }
.tree-node-row:hover { background: rgba(255, 255, 255, 0.04); }
.tree-node-row.is-root { background: rgba(255, 255, 255, 0.02); margin-top: 4px; }
.expand-icon-btn { width: 20px !important; height: 20px !important; color: var(--ui-kit-text-secondary) !important; transition: transform 0.2s ease; }
.expand-icon-btn.is-open { transform: rotate(90deg); color: var(--ui-kit-primary) !important; }
.expand-placeholder { width: 20px; }
.node-label { font-size: 0.95rem; color: var(--ui-kit-text-primary); }
.text-primary { color: var(--ui-kit-primary) !important; }
.percentage-wrapper { width: 125px; flex-shrink: 0; }
.percentage-bar { width: 70px; background: rgba(255, 255, 255, 0.08); }
.percentage-text { font-family: var(--v-font-body); color: var(--ui-kit-text-secondary); min-width: 42px; text-align: right; white-space: nowrap !important; }
.node-duration { font-family: var(--v-font-body); font-size: 1rem; color: var(--ui-kit-text-primary); min-width: 80px; text-align: right; }
.entry-leaf-row { background: rgba(255, 255, 255, 0.015); border-left: 2px solid rgba(var(--v-theme-primary), 0.4); transition: background 0.15s ease; }
.entry-leaf-row:hover { background: rgba(255, 255, 255, 0.035); }
.next-day-badge { font-size: 0.75rem; font-weight: 700; color: var(--ui-kit-primary); background: rgba(var(--v-theme-primary), 0.15); padding: 1px 4px; border-radius: 4px; line-height: 1; }
.entry-duration { font-family: var(--v-font-body); font-size: 0.9rem; color: var(--ui-kit-text-secondary); min-width: 75px; text-align: right; }
.cursor-pointer { cursor: pointer; }
.entry-tag-badge { border-radius: 4px; padding: 1px 6px; font-size: 0.72rem; font-weight: 700; line-height: 1.3; max-width: 110px; }
.entry-tag-more { background: rgba(255, 255, 255, 0.08); color: var(--ui-kit-text-secondary); cursor: help; }
</style>
