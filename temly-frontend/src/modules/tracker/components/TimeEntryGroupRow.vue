<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatDurationClock } from '@/modules/tracker/utils/history'
import type { TimerEntryGroupDto, TimeEntryResponse, UpdateTimeEntryRequest, SuggestedTask } from '@/modules/tracker/types'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import TimeEntryRow from './TimeEntryRow.vue'
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import DescriptionInput from './DescriptionInput.vue'
import { useUserLimits } from '@/modules/limits/composables/useUserLimits'
import { useTimeLock } from '@/modules/workspace/composables/useTimeLock'

const workspaceStore = useWorkspaceStore()
const { t } = useI18n()

const props = defineProps<{ group: TimerEntryGroupDto }>()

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
const isMultiple = computed(() => props.group.entries.length > 1)
const count = computed(() => props.group.entries.length)
const formattedTotalDuration = computed(() => formatDurationClock(props.group.totalDurationSeconds))
const tagIds = computed(() => props.group.tags?.map(t => t.id) || [])
const isArchived = computed(() => Boolean(props.group.isProjectArchived))

// Групповые действия уходят одним batch-запросом, который бэкенд принимает не больше maxBatchSize записей
const { maxBatchSize } = useUserLimits()
const isBatchLocked = computed(() => maxBatchSize.value !== null && count.value > maxBatchSize.value)

// Групповые правки уходят одним batch-запросом: если заблокирована хоть одна запись, бэкенд отклоняет всю группу
const { isStartLocked } = useTimeLock()
const isGroupLocked = computed(() => props.group.entries.some(e => isStartLocked(e.startTime)))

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
function handleContinueGroup() { 
  if (props.group.entries.length > 0 && !isArchived.value) {
    emit('continue', singleEntry.value) 
  }
}

function handleDeleteGroup() {
  const desc = props.group.description || t('tracker.noDescription')
  if (confirm(t('tracker.deleteGroupConfirm', { count: count.value, desc }))) emit('delete-group', props.group)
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
    />

    <template v-else>
      <v-card
        variant="flat"
        class="group-header-card pa-3 px-4 rounded-xl"
        :class="{ 'is-open': isExpanded }"
        :title="isBatchLocked ? t('tracker.groupTooLarge', { max: maxBatchSize }) : isGroupLocked ? t('tracker.groupWorkspaceLocked') : undefined"
      >
        <div class="d-flex align-center ga-3 min-w-0 cursor-pointer" @click="toggleExpand">
          <div class="group-expand-btn" :class="{ 'is-active': isExpanded }" :title="t('tracker.expandCollapse')" @click.stop="toggleExpand">
            <span class="group-count-number">{{ count }}</span>
            <v-icon :icon="isExpanded ? 'mdi-chevron-down' : 'mdi-chevron-right'" size="16" class="group-expand-icon" />
          </div>

          <div class="field-desc-wrapper min-w-0 w-100" :class="{ 'is-locked': isBatchLocked || isGroupLocked }" :inert="isGroupLocked" @click.stop>
            <DescriptionInput :model-value="group.description" density="compact" :placeholder="t('tracker.noDescription')" @save="onGroupDescriptionSave" @task-selected="onGroupTaskSelected" />
          </div>
        </div>

        <div class="field-project-wrapper min-w-0" @click.stop>
          <ClientProjectSelector
            :model-value="group.projectId"
            :project-name="group.projectName"
            :client-name="group.clientName"
            :client-color="group.clientColor"
            :is-archived="isArchived"
            :disabled="isBatchLocked || isGroupLocked"
            density="compact"
            @update:model-value="onGroupProjectChanged"
          />
        </div>

        <div class="field-tags-wrapper min-w-0" :class="{ 'is-locked': isBatchLocked || isGroupLocked }" :inert="isGroupLocked" @click.stop>
          <TagSelector
            :model-value="tagIds" 
            density="compact"
            limit-entry-tags
            :allow-create="workspaceStore.canManageEntities"
            @update:model-value="onGroupTagsChanged"
          />
        </div>

        <div class="min-w-0"></div>

        <div class="d-flex justify-end min-w-0">
          <span class="group-total-time">{{ formattedTotalDuration }}</span>
        </div>

        <div class="d-flex align-center justify-end ga-1 min-w-0">
          <v-btn
            icon="mdi-play"
            size="default"
            variant="text"
            :color="isArchived ? 'medium-emphasis' : 'success'"
            :disabled="isArchived"
            :title="isArchived ? t('tracker.archivedProjectTooltip') : t('tracker.continueTask')"
            @click="handleContinueGroup"
          />
          <v-icon v-if="isGroupLocked" icon="mdi-lock-outline" size="18" class="text-medium-emphasis" :title="t('tracker.groupWorkspaceLocked')" />
          <v-btn v-else icon="mdi-trash-can-outline" size="default" variant="text" color="error" :title="t('tracker.deleteGroup')" :disabled="isBatchLocked" @click="handleDeleteGroup" />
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
          />
        </div>
      </v-expand-transition>
    </template>
  </div>
</template>

<style scoped>
.group-header-card {
  display: grid;
  grid-template-columns: minmax(150px, 1fr) 200px 190px 240px 90px 80px;
  align-items: center;
  gap: 1.25rem;
  background: var(--code-bg) !important;
  border: 1px solid var(--border);
  transition: all 0.2s ease;
}

.group-header-card:hover { border-color: var(--accent-border); }
.group-header-card .is-locked { pointer-events: none; opacity: 0.5; }
.group-header-card.is-open { border-bottom-left-radius: 0 !important; border-bottom-right-radius: 0 !important; }

.group-total-time { font-family: var(--mono); font-weight: 700; font-size: 1.2rem; color: var(--text-h); min-width: 75px; text-align: right; }
.min-w-0 { min-width: 0; }
.cursor-pointer { cursor: pointer; }

.group-expand-btn { display: inline-flex; align-items: center; gap: 4px; padding: 4px 8px; background: rgba(255, 255, 255, 0.04); border: 1px solid var(--border); border-radius: 6px; color: var(--text-h); font-family: var(--mono); font-size: 0.9rem; font-weight: 700; flex-shrink: 0; user-select: none; transition: all 0.2s ease; }
.group-expand-btn:hover, .group-expand-btn.is-active { border-color: var(--accent); background: var(--accent-bg); color: var(--accent); }
.group-expand-icon { color: var(--text); transition: transform 0.2s ease, color 0.2s ease; }
.group-expand-btn:hover .group-expand-icon, .group-expand-btn.is-active .group-expand-icon { color: var(--accent); }

@media (max-width: 1024px) {
  .group-header-card { grid-template-columns: 1fr; gap: 0.5rem; }
}
</style>