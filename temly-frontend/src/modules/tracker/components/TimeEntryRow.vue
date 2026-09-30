<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { formatDurationClock, isValidTimeRange } from '@/modules/tracker/utils/history'
import type { TimeEntryResponse, UpdateTimeEntryRequest } from '@/modules/tracker/types'
import TimeRangeInput from './TimeRangeInput.vue'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DescriptionInput from './DescriptionInput.vue'

const { t } = useI18n()
const timer = useTimerStore()

const props = withDefaults(
  defineProps<{
    entry: TimeEntryResponse
    isSubRow?: boolean
  }>(),
  {
    isSubRow: false
  }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete', entry: TimeEntryResponse): void
  (e: 'continue', entry: TimeEntryResponse): void
  (e: 'stop', entry: TimeEntryResponse): void
}>()

const validationError = ref('')

const isRunning = computed(() => Boolean(props.entry.isRunning || !props.entry.endTime))

const durationSeconds = computed(() => {
  if (isRunning.value) {
    return timer.elapsedSeconds > 0 
      ? timer.elapsedSeconds 
      : Math.max(0, Math.floor((Date.now() - new Date(props.entry.startTime).getTime()) / 1000))
  }
  return props.entry.durationSeconds ?? props.entry.duration ?? 0
})

const formattedDuration = computed(() => formatDurationClock(durationSeconds.value))
const tagIds = computed(() => props.entry.tags?.map(t => t.id) || [])

function buildUpdateData(override: Partial<UpdateTimeEntryRequest>): UpdateTimeEntryRequest {
  return {
    description: props.entry.description,
    projectId: props.entry.projectId,
    startTime: props.entry.startTime,
    endTime: props.entry.endTime,
    tagIds: tagIds.value,
    ...override
  }
}

function onSaveDescription(newDesc: string) {
  const trimmed = newDesc.trim()
  if (trimmed !== (props.entry.description || '')) {
    emit('update', { id: props.entry.id, data: buildUpdateData({ description: trimmed || null }) })
  }
}

function onProjectSelected(newProjectId: number | null) {
  if (newProjectId !== props.entry.projectId) {
    emit('update', { id: props.entry.id, data: buildUpdateData({ projectId: newProjectId ?? null }) })
  }
}

function onTagsSelected(newTagIds: number[]) {
  emit('update', { id: props.entry.id, data: buildUpdateData({ tagIds: newTagIds }) })
}

function onSaveTimeRange(range: { startTime: string; endTime: string }) {
  validationError.value = ''
  if (!isValidTimeRange(range.startTime, range.endTime)) {
    validationError.value = t('tracker.overlapError')
    return
  }
  emit('update', { id: props.entry.id, data: buildUpdateData({ startTime: range.startTime, endTime: range.endTime }) })
}
</script>

<template>
    <v-card
      variant="flat"
      class="entry-row pa-3 px-4 rounded-xl"
      :class="{ 
        'is-sub-row': isSubRow, 
        'has-error': !!validationError,
        'is-running-row': isRunning 
      }"
    >
    <!-- 1. Описание -->
    <div class="field-desc-wrapper min-w-0">
      <DescriptionInput
        :model-value="entry.description"
        density="compact"
        :placeholder="t('tracker.noDescription')"
        @save="onSaveDescription"
      />
    </div>

    <!-- 2. Клиент -> Проект -->
    <div class="field-project-wrapper min-w-0">
      <ClientProjectSelector
        :model-value="entry.projectId"
        density="compact"
        @update:model-value="onProjectSelected"
      />
    </div>

    <!-- 3. Теги -->
    <div class="field-tags-wrapper min-w-0">
      <TagSelector
        :model-value="tagIds"
        density="compact"
        @update:model-value="onTagsSelected"
      />
    </div>

    <!-- 4. Время (для активной записи оставляем чистую пустоту) -->
    <div class="field-time-wrapper d-flex align-center justify-end min-w-0">
      <TimeRangeInput
        v-if="!isRunning"
        :start-time="entry.startTime"
        :end-time="entry.endTime"
        :days-offset="entry.daysOffset"
        @save="onSaveTimeRange"
      />
    </div>

    <!-- 5. Длительность (подсвечивается фирменным цветом) -->
    <div class="field-duration-wrapper d-flex justify-end min-w-0">
      <span class="duration-text" :class="{ 'is-running': isRunning }">
        {{ formattedDuration }}
      </span>
    </div>

    <!-- 6. Кнопки действий -->
    <div class="field-actions-wrapper d-flex align-center justify-end ga-1 min-w-0">
      <v-btn
        v-if="isRunning"
        icon="mdi-stop"
        size="default"
        variant="text"
        color="error"
        :title="t('tracker.stop')"
        @click="emit('stop', entry)"
      />
      <v-btn
        v-else
        icon="mdi-play"
        size="default"
        variant="text"
        color="success"
        :title="t('tracker.continueTracking')"
        @click="emit('continue', entry)"
      />

      <v-btn
        icon="mdi-trash-can-outline"
        size="default"
        variant="text"
        color="error"
        :title="t('tracker.deleteEntry')"
        @click="emit('delete', entry)"
      />
    </div>

    <!-- Ошибка валидации -->
    <div v-if="validationError" class="row-error-banner">
      <v-icon icon="mdi-alert-circle-outline" size="18" color="error" />
      <span>{{ validationError }}</span>
    </div>
  </v-card>
</template>

<style scoped>
.entry-row {
  position: relative;
  display: grid;
  grid-template-columns: minmax(150px, 1fr) 200px 180px 240px 90px 80px;
  align-items: center;
  gap: 1.25rem;
  background: var(--card-bg) !important;
  border: 1px solid var(--border);
  transition: all 0.2s ease;
}

.entry-row:hover { border-color: var(--accent-border); }
.entry-row.is-sub-row {
  background: var(--card-bg) !important;
  border-left: 3px solid var(--accent);
  border-radius: 0 8px 8px 0;
  margin-left: 2rem;
}
.entry-row.has-error { border-color: #ef4444 !important; }

.duration-text {
  font-family: var(--mono);
  font-weight: 700;
  font-size: 1.2rem;
  color: var(--text-h);
  min-width: 75px;
  text-align: right;
  transition: color 0.2s ease;
}

.min-w-0 { min-width: 0; }

.row-error-banner {
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  padding-top: 0.5rem;
  margin-top: -0.25rem;
  border-top: 1px dashed rgba(239, 68, 68, 0.3);
  color: #ef4444;
  font-size: 0.85rem;
  font-weight: 500;
}

.entry-row.is-running-row {
  border-left: 3px solid var(--accent) !important;
  box-shadow: -3px 0 12px rgba(170, 59, 255, 0.25);
}

.duration-text.is-running {
  color: var(--accent) !important;
  text-shadow: 0 0 10px rgba(170, 59, 255, 0.4);
  letter-spacing: 0.03em;
}

@media (max-width: 1024px) {
  .entry-row { grid-template-columns: 1fr; gap: 0.5rem; }
  .field-duration-wrapper, .field-time-wrapper, .field-actions-wrapper {
    justify-content: flex-start !important;
  }
}
</style>