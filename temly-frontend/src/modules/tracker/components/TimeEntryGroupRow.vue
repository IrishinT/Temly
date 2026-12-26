<script setup lang="ts">
import { ref, computed, inject } from 'vue'
import { useI18n } from 'vue-i18n'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import dayjs from 'dayjs'
import type { TimerEntryGroupDto, TimeEntryResponse, UpdateTimeEntryRequest, SuggestedTask } from '@/modules/tracker/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import TimeEntryRow from './TimeEntryRow.vue'
import TimeEntryAuditPanel from './TimeEntryAuditPanel.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { latestExternalEdit } from '@/modules/tracker/utils/entryEdit'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DescriptionInput from './DescriptionInput.vue'
import { useUserLimits } from '@/modules/limits/composables/useUserLimits'
import { useTimeLock } from '@/modules/workspace/composables/useTimeLock'
import { TRACKER_ENTRY_CONTEXT, isReadOnlyEntry, timeEntryContextKey, timeEntryOptionsKey } from '@/modules/tracker/utils/entryContext'

const workspaceStore = useWorkspaceStore()
const { t } = useI18n()

const props = defineProps<{ group: TimerEntryGroupDto }>()

// Контекст списка: в отчётах показываем участника группы и не даём запускать чужие записи
const entryContext = inject(timeEntryContextKey, computed(() => TRACKER_ENTRY_CONTEXT))
const options = inject(timeEntryOptionsKey, undefined)
const isReportContext = computed(() => entryContext.value.mode === 'report')

const emit = defineEmits<{
  (e: 'update', payload: { id: number; data: UpdateTimeEntryRequest }): void
  (e: 'delete-entry', entry: TimeEntryResponse): void
  (e: 'delete-group', group: TimerEntryGroupDto): void
  (e: 'update-group-project', payload: { group: TimerEntryGroupDto; projectId: number | null }): void
  (e: 'update-group-tags', payload: { group: TimerEntryGroupDto; tagIds: number[] }): void
  (e: 'update-group-description', payload: { group: TimerEntryGroupDto; description: string | null }): void
  (e: 'update-group-task', payload: { group: TimerEntryGroupDto; task: SuggestedTask }): void
  (e: 'continue', entry: TimeEntryResponse): void
}>()

const isExpanded = ref(false)
const deleteGroupDialogOpen = ref(false)
const auditOpen = ref(false)
const auditedEntry = ref<TimeEntryResponse | null>(null)
const isMultiple = computed(() => props.group.entries.length > 1)
// Признак группы: последняя правка среди записей группы, сделанная не её автором
const authStore = useAuthStore()
const lastEdit = computed(() => latestExternalEdit(props.group.entries, authStore.user?.id))
const count = computed(() => props.group.entries.length)
const formattedTotalDuration = computed(() => formatDurationClock(props.group.totalDurationSeconds))
const manualEntryCount = computed(() => props.group.entries.filter(entry => entry.isManual === true).length)
const lastEditLabel = computed(() => {
  if (!lastEdit.value) return null
  const date = lastEdit.value.at ? dayjs(lastEdit.value.at).format('D MMMM YYYY HH:mm') : ''
  return t('tracker.editedBy', { name: lastEdit.value.name, date })
})
const hasStatus = computed(() => manualEntryCount.value > 0 || lastEditLabel.value !== null)
const tagIds = computed(() => props.group.tags?.map(t => t.id) || [])
const isArchived = computed(() => Boolean(props.group.isProjectArchived))

// Групповые действия уходят одним batch-запросом, который бэкенд принимает не больше maxBatchSize записей
const { maxBatchSize } = useUserLimits(() => !options)
const isBatchLocked = computed(() => !options && maxBatchSize.value !== null && count.value > maxBatchSize.value)

// Групповые правки уходят одним batch-запросом: если заблокирована хоть одна запись, бэкенд отклоняет всю группу
const { isStartLocked } = useTimeLock(() => !options)
const isGroupLocked = computed(() => props.group.entries.some(e => isStartLocked(e.startTime)))
// Чужая группа в отчётах: поля только для просмотра, разворачивание остаётся доступным
const isReadOnly = computed(() => isReadOnlyEntry(entryContext.value, props.group.userId))
const isFieldsLocked = computed(() => isGroupLocked.value || isReadOnly.value)

// Гарантированно обогащаем одиночную запись метаданными группы
const singleEntry = computed<TimeEntryResponse>(() => {
  const e = props.group.entries[0] || ({} as TimeEntryResponse)
  return {
    ...e,
    projectId: e.projectId ?? props.group.projectId,
    projectName: e.projectName ?? props.group.projectName,
    clientId: e.clientId ?? props.group.clientId,
    clientName: e.clientName ?? props.group.clientName,
    clientColor: e.clientColor ?? props.group.clientColor,
    isProjectArchived: e.isProjectArchived ?? props.group.isProjectArchived,
    tags: (e.tags && e.tags.length > 0) ? e.tags : (props.group.tags || [])
  }
})

function getEnrichedSubEntry(sub: TimeEntryResponse): TimeEntryResponse {
  return {
    ...sub,
    projectId: sub.projectId ?? props.group.projectId,
    projectName: sub.projectName ?? props.group.projectName,
    clientId: sub.clientId ?? props.group.clientId,
    clientName: sub.clientName ?? props.group.clientName,
    clientColor: sub.clientColor ?? props.group.clientColor,
    isProjectArchived: sub.isProjectArchived ?? props.group.isProjectArchived,
    tags: (sub.tags && sub.tags.length > 0) ? sub.tags : (props.group.tags || [])
  }
}

function toggleExpand() { isExpanded.value = !isExpanded.value }
function showAudit(entry: TimeEntryResponse) {
  auditedEntry.value = entry
  auditOpen.value = true
}
function setAuditOpen(value: boolean) {
  auditOpen.value = value
  if (!value) auditedEntry.value = null
}
function handleContinueGroup() {
  if (props.group.entries.length > 0 && !isArchived.value) {
    emit('continue', singleEntry.value)
  }
}

function handleDeleteGroup() {
  deleteGroupDialogOpen.value = true
}

function confirmDeleteGroup() {
  deleteGroupDialogOpen.value = false
  emit('delete-group', props.group)
}

function onGroupProjectChanged(projectId: number | null) { if (projectId !== props.group.projectId) emit('update-group-project', { group: props.group, projectId: projectId ?? null }) }
function onGroupTagsChanged(tagIds: number[]) { emit('update-group-tags', { group: props.group, tagIds }) }
// Выбор задачи из истории применяет описание, проект и теги ко всей группе одним запросом
function onGroupTaskSelected(task: SuggestedTask) {
  emit('update-group-task', { group: props.group, task })
}

function onGroupDescriptionSave(newDesc: string) {
  const trimmed = newDesc.trim()
  if (trimmed !== (props.group.description || '')) emit('update-group-description', { group: props.group, description: trimmed || null })
}
</script>

<template>
  <div class="d-flex flex-column ga-1">
    <TimeEntryRow
      v-if="!isMultiple"
      :entry="singleEntry"
      @update="emit('update', $event)"
      @delete="emit('delete-entry', $event)"
      @continue="emit('continue', $event)"
      @audit="showAudit"
    />

    <template v-else>
      <v-card
        variant="flat"
        class="group-header-card pa-3 px-4 rounded-xl"
        :class="{ 'is-open': isExpanded, 'with-member': isReportContext, 'has-status': hasStatus && !isExpanded }"
        :title="isBatchLocked ? t('tracker.groupTooLarge', { max: maxBatchSize }) : isGroupLocked ? t('tracker.groupWorkspaceLocked') : undefined"
      >
        <div class="group-head d-flex align-center ga-3 min-w-0 cursor-pointer" @click="toggleExpand">
          <div class="group-expand-btn" :class="{ 'is-active': isExpanded }" :title="t('tracker.expandCollapse')" @click.stop="toggleExpand">
            <span class="group-count-number">{{ count }}</span>
            <v-icon :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'" size="16" class="group-expand-icon" />
          </div>

          <div class="field-desc-wrapper min-w-0 w-100" :class="{ 'is-locked': isBatchLocked || isFieldsLocked }" :inert="isFieldsLocked" @click.stop>
            <DescriptionInput :model-value="group.description" density="compact" :placeholder="t('tracker.noDescription')" @save="onGroupDescriptionSave" @task-selected="onGroupTaskSelected" />
          </div>
        </div>

        <div class="group-meta">
          <v-text-field
            v-if="isReportContext"
            :model-value="group.userName"
            class="member-field"
            disabled
            density="compact"
            variant="outlined"
            rounded="lg"
            hide-details
            prepend-inner-icon="mdi-account-outline"
          />
        <div class="field-project-wrapper min-w-0" @click.stop>
          <ClientProjectSelector
            :projects="options?.projects"
            :model-value="group.projectId"
            :project-name="group.projectName"
            :client-name="group.clientName"
            :client-color="group.clientColor"
            :is-archived="isArchived"
            :disabled="isBatchLocked || isFieldsLocked"
            density="compact"
            @update:model-value="onGroupProjectChanged"
          />
        </div>

        <div class="field-tags-wrapper min-w-0" :class="{ 'is-locked': isBatchLocked || isFieldsLocked }" :inert="isFieldsLocked" @click.stop>
          <TagSelector
            :tags="options?.tags"
            :max-tags="options ? 4 : undefined"
            :model-value="tagIds"
            density="compact"
            limit-entry-tags
            :allow-create="workspaceStore.canManageEntities"
            @update:model-value="onGroupTagsChanged"
          />
        </div>

        </div>

        <div class="group-time">
          <div class="min-w-0 group-spacer"></div>

          <div class="d-flex align-center justify-end ga-2 min-w-0">
            <span class="group-total-time">{{ formattedTotalDuration }}</span>
          </div>
        </div>

        <div class="group-actions d-flex align-center justify-end ga-1 min-w-0">
          <v-btn
            v-if="entryContext.mode !== 'report'"
            icon="mdi-play"
            size="default"
            variant="text"
            :color="isArchived ? 'medium-emphasis' : 'success'"
            :disabled="isArchived"
            :title="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTask')"
            @click="handleContinueGroup"
          />
          <v-icon v-if="isGroupLocked" icon="mdi-lock-outline" size="18" class="text-medium-emphasis" :title="t('tracker.groupWorkspaceLocked')" />
          <v-btn v-else-if="entryContext.canDelete && !isReadOnly" icon="mdi-trash-can-outline" size="default" variant="text" color="error" :title="t('tracker.deleteGroup')" :disabled="isBatchLocked" @click="handleDeleteGroup" />
        </div>

        <div v-if="hasStatus && !isExpanded" class="entry-status text-medium-emphasis">
          <span v-if="manualEntryCount > 0" class="entry-status-item">
            <v-icon icon="mdi-pencil-outline" size="18" color="warning" aria-hidden="true" />
            <span>{{ t('tracker.manualTimeEntriesCount', { count: manualEntryCount }) }}</span>
          </span>
          <span v-if="lastEditLabel" class="entry-status-item">
            <v-icon icon="mdi-account-edit-outline" size="18" aria-hidden="true" />
            <span>{{ lastEditLabel }}</span>
          </span>
        </div>
      </v-card>

      <v-expand-transition>
        <div v-if="isExpanded" class="d-flex flex-column ga-1">
          <TimeEntryRow
            v-for="subEntry in group.entries"
            :key="subEntry.id"
            :entry="getEnrichedSubEntry(subEntry)"
            :isSubRow="true"
            @update="emit('update', $event)"
            @delete="emit('delete-entry', $event)"
            @continue="emit('continue', $event)"
            @audit="showAudit"
          />
        </div>
      </v-expand-transition>
    </template>
    <TimeEntryAuditPanel
      v-if="auditedEntry"
      :model-value="auditOpen"
      :entry="auditedEntry"
      @update:model-value="setAuditOpen"
    />
    <v-dialog v-model="deleteGroupDialogOpen" max-width="440">
      <UiKitDialogFrame :ui-kit="!!options" variant="danger" class="bg-surface rounded-xl border pa-2 danger-dialog" elevation="6" header-class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2" content-class="px-5 pt-2 pb-4 text-body-2 text-medium-emphasis" actions-class="px-5 pb-4 pt-2 d-flex ga-3">
        <template #header>
          <v-icon icon="mdi-alert-octagon" size="24" color="error" />
          {{ t('tracker.deleteGroup') }}
        </template>
        <template #content>
          {{ t('tracker.deleteGroupConfirm', {
            count,
            desc: props.group.description || t('tracker.noDescription')
          }) }}
        </template>
        <template #actions>
          <v-btn
            variant="tonal"
            size="large"
            class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
            :class="options ? ['ui-kit-confirm-cancel', 'ui-kit-secondary-action', 'ui-kit-secondary-neutral'] : undefined"
            @click="deleteGroupDialogOpen = false"
          >
            {{ t('common.cancel') }}
          </v-btn>
          <v-btn
            color="error"
            variant="flat"
            size="large"
            class="text-none font-weight-bold flex-1-1 rounded-lg"
            :class="options ? ['ui-kit-confirm-action', 'ui-kit-semantic-action', 'ui-kit-semantic-filled', 'ui-kit-semantic-filled-balanced', 'ui-kit-semantic-danger'] : undefined"
            @click="confirmDeleteGroup"
          >
            {{ t('common.delete') }}
          </v-btn>
        </template>
      </UiKitDialogFrame>
    </v-dialog>
  </div>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.danger-dialog {
  border-color: rgba(239, 68, 68, 0.35) !important;
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
}

.group-header-card {
  display: grid;
  grid-template-columns: minmax(150px, 1fr) 200px 190px 240px 90px 80px;
  align-items: center;
  gap: 1.25rem;
  background: var(--ui-kit-surface) !important;
  border: 1px solid var(--ui-kit-border);
  transition: all 0.2s ease;
}

.group-header-card:hover { border-color: var(--ui-kit-primary-border); }

/* Контейнеры группы: в трекере прозрачны для сетки, в отчётах — блоки (вариант B) */
.group-meta, .group-time { display: contents; }
/* Фиксированные ширины колонок метаданных: поля стоят вплотную и выровнены между строками */
.member-field { width: 100%; }
.entry-status {
  grid-column: 1 / -1;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 24px;
  padding-top: 8px;
  border-top: 1px solid var(--ui-kit-border);
  font-size: 0.875rem;
  line-height: 1.25rem;
}
.entry-status-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  overflow-wrap: anywhere;
}
.entry-status-item .v-icon { flex-shrink: 0; }
@media (min-width: 1025px) {
  .group-header-card.with-member {
    /* Та же фиксированная колонка времени, что и у дочерних записей (см. TimeEntryRow) */
    grid-template-columns: minmax(0, 1fr) 400px 80px;
    grid-template-areas: "head time actions" "meta time actions";
    gap: 10px 20px;
  }
  .group-header-card.with-member.has-status { grid-template-areas: "head time actions" "meta time actions" "status status status"; }
  .group-header-card.with-member .group-head { grid-area: head; min-width: 0; }
  .group-header-card.with-member .group-meta { display: grid; grid-template-columns: 200px minmax(0, 1fr) 180px; align-items: center; gap: 8px; min-width: 0; grid-area: meta; }
  .group-header-card.with-member .group-time { display: flex; align-items: center; justify-content: flex-end; gap: 14px; grid-area: time; }
  .group-header-card.with-member .group-spacer { display: none; }
  .group-header-card.with-member .group-actions { grid-area: actions; }
  .group-header-card.with-member .entry-status { grid-area: status; }
}
.group-header-card .is-locked { pointer-events: none; opacity: 0.5; }
.group-header-card.is-open { border-bottom-left-radius: 0 !important; border-bottom-right-radius: 0 !important; }

.group-total-time { font-family: var(--v-font-body); font-weight: 700; font-size: 1.2rem; color: var(--ui-kit-text-primary); min-width: 75px; text-align: right; }
.min-w-0 { min-width: 0; }
.cursor-pointer { cursor: pointer; }

.group-expand-btn { display: inline-flex; align-items: center; gap: 4px; padding: 4px 8px; background: rgba(255, 255, 255, 0.04); border: 1px solid var(--ui-kit-border); border-radius: 6px; color: var(--ui-kit-text-primary); font-family: var(--v-font-body); font-size: 0.9rem; font-weight: 700; flex-shrink: 0; user-select: none; transition: all 0.2s ease; }
.group-expand-btn:hover, .group-expand-btn.is-active { border-color: var(--ui-kit-primary); background: var(--ui-kit-selection-bg); color: var(--ui-kit-primary); }
.group-expand-icon { color: var(--ui-kit-text-secondary); transition: transform 0.2s ease, color 0.2s ease; }
.group-expand-btn:hover .group-expand-icon, .group-expand-btn.is-active .group-expand-icon { color: var(--ui-kit-primary); }

@media (max-width: 1024px) {
  .group-header-card { grid-template-columns: 1fr; gap: 0.5rem; }
}
</style>
