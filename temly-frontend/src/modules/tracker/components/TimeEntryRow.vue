<script setup lang="ts">
import BaseButton from '@/common/components/BaseButton.vue'
import { ref, computed, inject } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { formatDurationClock, isValidTimeRange } from '@/modules/tracker/utils/history'
import { useUserLimits } from '@/modules/limits/composables/useUserLimits'
import type { TimeEntryResponse, UpdateTimeEntryRequest, SuggestedTask } from '@/modules/tracker/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useTimeLock } from '@/modules/workspace/composables/useTimeLock'
import TimeRangeInput from './TimeRangeInput.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { externalEdit } from '@/modules/tracker/utils/entryEdit'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import { TRACKER_ENTRY_CONTEXT, isReadOnlyEntry, timeEntryContextKey, timeEntryOptionsKey } from '@/modules/tracker/utils/entryContext'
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
  (e: 'audit', entry: TimeEntryResponse): void
}>()

const validationError = ref('')
const authStore = useAuthStore()
// Признак только для правок другим человеком: самоправку владельца не показываем
const edit = computed(() => externalEdit(props.entry, authStore.user?.id))

const formattedDuration = computed(() => formatDurationClock(props.entry.durationSeconds ?? props.entry.duration ?? 0))
const tagIds = computed(() => props.entry.tags?.map(t => t.id) || [])
const isArchived = computed(() => Boolean(props.entry.isProjectArchived))

// Контекст списка: в отчётах показываем участника и не даём запускать чужую запись
const entryContext = inject(timeEntryContextKey, computed(() => TRACKER_ENTRY_CONTEXT))
const options = inject(timeEntryOptionsKey, undefined)
const isReportContext = computed(() => entryContext.value.mode === 'report')
const hasStatus = computed(() => isReportContext.value && (props.entry.isManual === true || edit.value !== null))
const externalEditLabel = computed(() => {
  if (!edit.value) return null
  const date = edit.value.at ? dayjs(edit.value.at).format('D MMMM YYYY HH:mm') : ''
  return t('tracker.editedBy', { name: edit.value.name, date })
})

const { maxBackdateDays } = useUserLimits(() => !options)
// Бэкенд не даёт менять время и проект записи, которая начата раньше «сейчас минус N суток» (ENTRY_LOCKED)
const isEntryLocked = computed(() =>
  !options && maxBackdateDays.value !== null &&
  dayjs(props.entry.startTime).isBefore(dayjs().subtract(maxBackdateDays.value * 24, 'hour'))
)

// Блокировка пространства закрывает все поля записи и удаление (бэкенд: WorkspaceLockPolicy)
const { isStartLocked } = useTimeLock(() => !options)
const isWorkspaceLocked = computed(() => isStartLocked(props.entry.startTime))
// Поля блокируются и при блокировке пространства, и если запись чужая для текущего пользователя
const isReadOnly = computed(() => isReadOnlyEntry(entryContext.value, props.entry.userId))
const isFieldsLocked = computed(() => isWorkspaceLocked.value || isReadOnly.value)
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
    class="entry-card entry-row pa-3 px-4"
    :class="{ 'is-sub-row': isSubRow, 'has-error': !!validationError, 'with-member': isReportContext, 'is-read-only': isReadOnly, 'has-status': hasStatus }"
  >
    <div class="field-desc-wrapper min-w-0" :class="{ 'is-locked': isFieldsLocked }" :inert="isFieldsLocked">
      <DescriptionInput :model-value="entry.description" density="compact" :placeholder="t('tracker.noDescription')" @save="onSaveDescription" @task-selected="onTaskSelected" />
    </div>

    <!-- Участник, проект и теги: в трекере прямые ячейки сетки, в отчётах — строка под описанием -->
    <div class="entry-meta">
      <v-text-field
        v-if="isReportContext && !isSubRow"
        :model-value="entry.userName"
        class="member-field form-field"
        readonly
        density="compact"
        variant="outlined"
        rounded="lg"
        hide-details
        prepend-inner-icon="mdi-account-outline"
      />
      <div
        class="field-project-wrapper min-w-0" :inert="isReadOnly"
        :title="lockedTitle"
      >
        <ClientProjectSelector
          :projects="options?.projects"
          :model-value="entry.projectId"
          :project-name="entry.projectName"
          :client-name="entry.clientName"
          :client-color="entry.clientColor"
          :is-archived="isArchived"
          :disabled="isFieldsLocked || isEntryLocked"
          density="compact"
          @update:model-value="onProjectSelected"
        />
      </div>

      <div class="field-tags-wrapper min-w-0" :class="{ 'is-locked': isFieldsLocked }" :inert="isFieldsLocked">
        <TagSelector
          :tags="options?.tags"
          :max-tags="options ? 4 : undefined"
          :model-value="tagIds"
          density="compact"
          limit-entry-tags
          :allow-create="workspaceStore.canManageEntities"
          @update:model-value="onTagsSelected"
        />
      </div>
    </div>

    <div class="entry-time">
    <div
      class="field-time-wrapper d-flex align-center justify-end min-w-0"
      :title="lockedTitle"
    >
      <TimeRangeInput
        :start-time="entry.startTime"
        :end-time="entry.endTime"
        :days-offset="entry.daysOffset"
        :disabled="isFieldsLocked || isEntryLocked"
        @save="onSaveTimeRange"
      />
    </div>

    <div class="field-duration-wrapper d-flex justify-end min-w-0">
      <span class="entry-duration">{{ formattedDuration }}</span>
    </div>
    </div>

    <div v-if="hasStatus" class="entry-status text-medium-emphasis">
      <span v-if="entry.isManual === true" class="entry-status-item">
        <v-icon icon="mdi-pencil-outline" size="18" color="semantic-warning" aria-hidden="true" />
        <span>{{ t('tracker.manualTimeEntryStatus') }}</span>
      </span>
      <span v-if="externalEditLabel" class="entry-status-item">
        <v-icon icon="mdi-account-edit-outline" size="18" aria-hidden="true" />
        <span>{{ externalEditLabel }}</span>
      </span>
    </div>

    <div class="field-actions-wrapper d-flex align-center justify-end ga-1 min-w-0">
      <v-tooltip v-if="!options && isReportContext && workspaceStore.canViewTimeEntryAudit" :text="t('tracker.audit.open')">
        <template #activator="{ props: tooltipProps }"><BaseButton v-bind="tooltipProps" kind="ghost" compact icon="mdi-history" size="small" :aria-label="t('tracker.audit.open')" @click="emit('audit', entry)" /></template>
      </v-tooltip>
      <!-- Кнопка Play заблокирована для архивных задач; в отчётах запуск чужой записи не предлагаем -->
      <v-tooltip v-if="entryContext.mode !== 'report'" :text="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTracking')">
        <template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-play" size="default" variant="text" class="entry-action entry-action--play" :aria-label="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTracking')" :disabled="isArchived" @click="!isArchived && emit('continue', entry)" /></template>
      </v-tooltip>
      <!-- Вместо корзины показываем замок: кнопки рядом не помещаются в колонку действий -->
      <v-icon v-if="isWorkspaceLocked" icon="mdi-lock-outline" size="18" class="text-medium-emphasis" :title="t('tracker.workspaceLocked')" />
      <v-tooltip v-else-if="entryContext.canDelete && !isReadOnly" :text="t('tracker.deleteEntry')"><template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-trash-can-outline" size="default" variant="text" class="entry-action entry-action--delete" :aria-label="t('tracker.deleteEntry')" @click="emit('delete', entry)" /></template></v-tooltip>
    </div>

    <div v-if="validationError" class="row-error-banner">
      <v-icon icon="mdi-alert-circle-outline" size="18" color="semantic-danger" />
      <span>{{ validationError }}</span>
    </div>
  </v-card>
</template>

<style src="./TimeEntryCard.css"></style>
<style scoped>
.entry-row.is-sub-row { border-left: 3px solid var(--primary); border-radius: 0 var(--radius-control) var(--radius-control) 0; margin-left: var(--space-6); }
.entry-row.has-error { border-color: var(--semantic-danger-border); }

/* Контейнеры строки: в трекере прозрачны для сетки, в отчётах — блоки (вариант B) */
.entry-meta, .entry-time { display: contents; }
/* Фиксированные ширины колонок метаданных: поля стоят вплотную и выровнены между строками */
.member-field { width: 100%; }
@media (min-width: 1025px) {
  .entry-row.with-member {
    /* Колонка времени фиксирована: иначе заголовок группы и дочерние записи дают разную ширину и сетка едет */
    grid-template-columns: minmax(0, 1fr) 400px 80px;
    grid-template-areas: "desc time actions" "meta time actions";
    gap: var(--space-2-5) var(--space-5);
  }
  .entry-row.with-member .field-desc-wrapper { grid-area: desc; }
  .entry-row.with-member.has-status { grid-template-areas: "desc time actions" "meta time actions" "status status status"; }
  .entry-row.with-member .entry-status { grid-area: status; }
  .entry-row.with-member .entry-meta { display: grid; grid-template-columns: 200px minmax(0, 1fr) 180px; align-items: center; gap: 8px; min-width: 0; grid-area: meta; }
  /* В подзаписи участника нет: проект занимает место участника, теги остаются справа как в заголовке группы */
  .entry-row.with-member.is-sub-row .entry-meta { grid-template-columns: minmax(0, 1fr) 180px; }
  .entry-row.with-member .entry-time { display: flex; align-items: center; justify-content: flex-end; gap: 20px; grid-area: time; }
  .entry-row.with-member .field-actions-wrapper { grid-area: actions; }
}

.row-error-banner { grid-column: 1 / -1; display: flex; align-items: center; gap: var(--space-2); color: var(--semantic-danger); font-size: var(--type-secondary-size); font-weight: 500; }

@media (max-width: 1024px) {
  .field-duration-wrapper, .field-time-wrapper, .field-actions-wrapper { justify-content: flex-start; }
}
</style>
