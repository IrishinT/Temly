<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { formatDurationClock, isValidTimeRange } from '@/modules/tracker/utils/history'
import { useUserLimits } from '@/modules/limits/composables/useUserLimits'
import type { TimeEntryResponse, UpdateTimeEntryRequest, SuggestedTask } from '@/modules/tracker/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useTimeLock } from '@/modules/workspace/composables/useTimeLock'
import TimeRangeInput from './TimeRangeInput.vue'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DescriptionInput from './DescriptionInput.vue'

const workspaceStore = useWorkspaceStore()
const { t } = useI18n()

const props = withDefaults(
  defineProps<{ entry: TimeEntryResponse; isSubRow?: boolean }>(),
  { isSubRow: false }
)

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete', entry: TimeEntryResponse): void
  (e: 'continue', entry: TimeEntryResponse): void
}>()

const validationError = ref('')
const formattedDuration = computed(() => formatDurationClock(props.entry.durationSeconds ?? props.entry.duration ?? 0))
const tagIds = computed(() => props.entry.tags?.map(t => t.id) || [])
const isArchived = computed(() => Boolean(props.entry.isProjectArchived))

const { maxBackdateDays } = useUserLimits()
// Бэкенд не даёт менять время и проект записи, которая начата раньше «сейчас минус N суток» (ENTRY_LOCKED)
const isEntryLocked = computed(() =>
  maxBackdateDays.value !== null &&
  dayjs(props.entry.startTime).isBefore(dayjs().subtract(maxBackdateDays.value * 24, 'hour'))
)

// Блокировка пространства закрывает все поля записи и удаление (бэкенд: WorkspaceLockPolicy)
const { isStartLocked } = useTimeLock()
const isWorkspaceLocked = computed(() => isStartLocked(props.entry.startTime))
const lockedTitle = computed(() => {
  if (isWorkspaceLocked.value) return t('tracker.workspaceLocked')
  return isEntryLocked.value ? t('tracker.backdateLocked') : undefined
})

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

// Задача из истории, выбранная в описании: её описание, проект и теги уже отправлены
const pendingTask = ref<SuggestedTask | null>(null)

function onTaskSelected(task: SuggestedTask) {
  pendingTask.value = task
  emit('update', {
    id: props.entry.id,
    data: buildUpdateData({
      description: task.rawDescription || null,
      projectId: task.projectId ?? null,
      tagIds: task.tagIds ?? []
    })
  })
}

function onSaveDescription(newDesc: string) {
  const trimmed = newDesc.trim()
  // Сохранение после выбора задачи пришло со старыми полями записи и вернуло бы старый проект
  const applied = pendingTask.value !== null && trimmed === pendingTask.value.rawDescription
  pendingTask.value = null
  if (applied) return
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
    :class="{ 'is-sub-row': isSubRow, 'has-error': !!validationError }"
  >
    <div class="field-desc-wrapper min-w-0" :class="{ 'is-locked': isWorkspaceLocked }" :inert="isWorkspaceLocked">
      <DescriptionInput :model-value="entry.description" density="compact" :placeholder="t('tracker.noDescription')" @save="onSaveDescription" @task-selected="onTaskSelected" />
    </div>

    <div
      class="field-project-wrapper min-w-0"
      :title="lockedTitle"
    >
      <ClientProjectSelector
        :model-value="entry.projectId"
        :project-name="entry.projectName"
        :client-name="entry.clientName"
        :client-color="entry.clientColor"
        :is-archived="isArchived"
        :disabled="isWorkspaceLocked || isEntryLocked"
        density="compact"
        @update:model-value="onProjectSelected"
      />
    </div>

    <div class="field-tags-wrapper min-w-0" :class="{ 'is-locked': isWorkspaceLocked }" :inert="isWorkspaceLocked">
      <TagSelector 
        :model-value="tagIds" 
        density="compact"
        limit-entry-tags
        :allow-create="workspaceStore.canManageEntities"
        @update:model-value="onTagsSelected"
      />
    </div>

    <div
      class="field-time-wrapper d-flex align-center justify-end min-w-0"
      :title="lockedTitle"
    >
      <TimeRangeInput
        :start-time="entry.startTime"
        :end-time="entry.endTime"
        :days-offset="entry.daysOffset"
        :disabled="isWorkspaceLocked || isEntryLocked"
        @save="onSaveTimeRange"
      />
    </div>

    <div class="field-duration-wrapper d-flex justify-end min-w-0">
      <span class="duration-text">{{ formattedDuration }}</span>
    </div>

    <div class="field-actions-wrapper d-flex align-center justify-end ga-1 min-w-0">
      <!-- Кнопка Play заблокирована для архивных задач -->
      <v-btn
        icon="mdi-play"
        size="default"
        variant="text"
        :color="isArchived ? 'medium-emphasis' : 'success'"
        :disabled="isArchived"
        :title="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTracking')"
        @click="!isArchived && emit('continue', entry)"
      />
      <!-- Вместо корзины показываем замок: кнопки рядом не помещаются в колонку действий -->
      <v-icon v-if="isWorkspaceLocked" icon="mdi-lock-outline" size="18" class="text-medium-emphasis" :title="t('tracker.workspaceLocked')" />
      <v-btn v-else icon="mdi-trash-can-outline" size="default" variant="text" color="error" :title="t('tracker.deleteEntry')" @click="emit('delete', entry)" />
    </div>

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
  grid-template-columns: minmax(150px, 1fr) 200px 190px 240px 90px 80px;
  align-items: center;
  gap: 1.25rem;
  background: var(--card-bg) !important;
  border: 1px solid var(--border);
  transition: all 0.2s ease;
}

.entry-row:hover { border-color: var(--accent-border); }
.entry-row.is-sub-row { background: var(--card-bg) !important; border-left: 3px solid var(--accent); border-radius: 0 8px 8px 0; margin-left: 2rem; }
.entry-row.has-error { border-color: #ef4444 !important; }

.duration-text { font-family: var(--mono); font-weight: 700; font-size: 1.2rem; color: var(--text-h); min-width: 75px; text-align: right; }
.min-w-0 { min-width: 0; }
.is-locked { opacity: 0.5; }

.row-error-banner { grid-column: 1 / -1; display: flex; align-items: center; gap: 0.5rem; padding-top: 0.5rem; margin-top: -0.25rem; border-top: 1px dashed rgba(239, 68, 68, 0.3); color: #ef4444; font-size: 0.85rem; font-weight: 500; }

@media (max-width: 1024px) {
  .entry-row { grid-template-columns: 1fr; gap: 0.5rem; }
  .field-duration-wrapper, .field-time-wrapper, .field-actions-wrapper { justify-content: flex-start !important; }
}
</style>