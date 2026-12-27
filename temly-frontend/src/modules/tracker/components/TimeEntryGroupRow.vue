<script setup lang="ts">
import BaseButton from '@/common/components/BaseButton.vue'
import { ref, computed, inject } from 'vue'
import { useI18n } from 'vue-i18n'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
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
        class="entry-card group-header-card pa-3 px-4"
        :class="{ 'is-open': isExpanded, 'with-member': isReportContext, 'is-read-only': isReadOnly, 'has-status': hasStatus && !isExpanded }"
        :title="isBatchLocked ? t('tracker.groupTooLarge', { max: maxBatchSize }) : isGroupLocked ? t('tracker.groupWorkspaceLocked') : undefined"
      >
        <div class="group-head d-flex align-center ga-3 min-w-0 cursor-pointer" @click="toggleExpand">
          <v-tooltip :text="t('tracker.expandCollapse')">
            <template #activator="{ props: tooltipProps }"><button v-bind="tooltipProps" type="button" :aria-expanded="isExpanded" :aria-label="t('tracker.expandCollapse')" class="group-expand-btn" :class="{ 'is-active': isExpanded }" @click.stop="toggleExpand"><span class="group-count-number">{{ count }}</span><v-icon :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'" size="16" class="group-expand-icon" /></button></template>
          </v-tooltip>

          <div class="field-desc-wrapper min-w-0 flex-grow-1" :class="{ 'is-locked': isBatchLocked || isFieldsLocked }" :inert="isFieldsLocked" @click.stop>
            <DescriptionInput :model-value="group.description" density="compact" :placeholder="t('tracker.noDescription')" @save="onGroupDescriptionSave" @task-selected="onGroupTaskSelected" />
          </div>
        </div>

        <div class="group-meta">
          <v-text-field
            v-if="isReportContext"
            :model-value="group.userName"
            class="member-field form-field"
            readonly
            density="compact"
            variant="outlined"
            rounded="lg"
            hide-details
            prepend-inner-icon="mdi-account-outline"
          />
          <div class="field-project-wrapper min-w-0" :inert="isReadOnly" @click.stop>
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
            <span class="entry-duration">{{ formattedTotalDuration }}</span>
          </div>
        </div>

        <div class="group-actions d-flex align-center justify-end ga-1 min-w-0">
          <v-tooltip v-if="entryContext.mode !== 'report'" :text="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTask')">
            <template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-play" size="default" variant="text" class="entry-action entry-action--play" :aria-label="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTask')" :disabled="isArchived" @click="handleContinueGroup" /></template>
          </v-tooltip>
          <v-icon v-if="isGroupLocked" icon="mdi-lock-outline" size="18" class="text-medium-emphasis" :title="t('tracker.groupWorkspaceLocked')" />
          <v-tooltip v-else-if="entryContext.canDelete && !isReadOnly" :text="t('tracker.deleteGroup')"><template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-trash-can-outline" size="default" variant="text" class="entry-action entry-action--delete" :aria-label="t('tracker.deleteGroup')" :disabled="isBatchLocked" @click="handleDeleteGroup" /></template></v-tooltip>
        </div>

        <div v-if="hasStatus && !isExpanded" class="entry-status text-medium-emphasis">
          <span v-if="manualEntryCount > 0" class="entry-status-item">
            <v-icon icon="mdi-pencil-outline" size="18" color="semantic-warning" aria-hidden="true" />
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
      <DialogFrame variant="danger">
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
          <DialogActions>
            <BaseButton kind="secondary" intent="cancel" @click="deleteGroupDialogOpen = false">{{ t('common.cancel') }}</BaseButton>
            <BaseButton kind="semantic-filled" semantic="error" intent="confirm" @click="confirmDeleteGroup">{{ t('common.delete') }}</BaseButton>
          </DialogActions>
        </template>
      </DialogFrame>
    </v-dialog>
  </div>
</template>

<style src="./TimeEntryCard.css"></style>
<style scoped>
.group-header-card.is-open { border-bottom-left-radius: 0; border-bottom-right-radius: 0; }

/* Контейнеры группы: в трекере прозрачны для сетки, в отчётах — блоки (вариант B) */
.group-meta, .group-time { display: contents; }
/* Фиксированные ширины колонок метаданных: поля стоят вплотную и выровнены между строками */
.member-field { width: 100%; }
@media (min-width: 1025px) {
  .group-header-card.with-member {
    /* Та же фиксированная колонка времени, что и у дочерних записей (см. TimeEntryRow) */
    grid-template-columns: minmax(0, 1fr) 400px 80px;
    grid-template-areas: "head time actions" "meta time actions";
    gap: var(--space-2-5) var(--space-5);
  }
  .group-header-card.with-member.has-status { grid-template-areas: "head time actions" "meta time actions" "status status status"; }
  .group-header-card.with-member .group-head { grid-area: head; min-width: 0; }
  .group-header-card.with-member .group-meta { display: grid; grid-template-columns: 200px minmax(0, 1fr) 180px; align-items: center; gap: 8px; min-width: 0; grid-area: meta; }
  .group-header-card.with-member .group-time { display: flex; align-items: center; justify-content: flex-end; gap: 14px; grid-area: time; }
  .group-header-card.with-member .group-spacer { display: none; }
  .group-header-card.with-member .group-actions { grid-area: actions; }
  .group-header-card.with-member .entry-status { grid-area: status; }
}
.cursor-pointer { cursor: pointer; }

.group-expand-btn { display: inline-flex; align-items: center; gap: var(--space-1); padding: var(--space-1) var(--space-2); background: var(--surface-elevated); border: 1px solid var(--border); border-radius: var(--radius-chip); color: var(--text-primary); font-family: var(--v-font-body); font-size: var(--type-control-size); font-weight: 700; flex-shrink: 0; user-select: none; transition: all 0.2s ease; }
.group-expand-btn:hover, .group-expand-btn.is-active { border-color: var(--primary); background: var(--selection-bg); color: var(--primary); }
.group-expand-icon { color: var(--text-secondary); transition: transform 0.2s ease, color 0.2s ease; }
.group-expand-btn:hover .group-expand-icon, .group-expand-btn.is-active .group-expand-icon { color: var(--primary); }

</style>
