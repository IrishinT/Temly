<script setup lang="ts">
import { computed, provide } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import TimeEntryDay from '@/modules/tracker/components/TimeEntryDay.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { canEditReportEntry, timeEntryContextKey, type TimeEntryContext } from '@/modules/tracker/utils/entryContext'
import { groupEntriesByDay } from '../../utils/entriesByDay'
import { useReportEntryMutations } from '../../composables/useReportEntryMutations'
import type { TimeEntryResponse, TimerEntryGroupDto, UpdateTimeEntryRequest } from '@/modules/tracker/types'
import type { ReportEntriesPage } from '../../types'

const props = withDefaults(defineProps<{ data?: ReportEntriesPage; isLoading: boolean; isError: boolean; readOnly?: boolean; uiKitDemo?: boolean }>(), { uiKitDemo: false })
const page = defineModel<number>('page', { required: true })

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const pageCount = computed(() => Math.max(1, props.data?.page.totalPages ?? 1))

// Группы считаются на странице: группа или день, разорванные границей страницы, появятся двумя частями
const days = computed(() => groupEntriesByDay(props.data?.content ?? []))

// Права по записи: OWNER и ADMIN правят любые записи (TIME_ENTRIES_MANAGE_ALL на бэкенде),
// остальные — только свои. Список не блокируем целиком: разворачивание групп доступно всем
const authStore = useAuthStore()
provide(timeEntryContextKey, computed<TimeEntryContext>(() => ({
  mode: 'report',
  canDelete: !props.readOnly,
  canEditUser: ownerId => !props.readOnly && canEditReportEntry(workspaceStore.canManageAllEntries, authStore.user?.id, ownerId)
})))

const mutations = useReportEntryMutations()

function onUpdateEntry(payload: { id: number; data: UpdateTimeEntryRequest }) {
  mutations.updateEntry.mutate(payload)
}

function onDeleteEntry(entry: TimeEntryResponse) {
  mutations.deleteEntry.mutate(entry.id)
}

function onDeleteGroup(group: TimerEntryGroupDto) {
  mutations.batchDelete.mutate({ ids: group.entries.map(e => e.id) })
}

function onGroupProject({ group, projectId }: { group: TimerEntryGroupDto; projectId: number | null }) {
  mutations.batchUpdate.mutate({
    ids: group.entries.map(e => e.id),
    projectId: projectId ?? undefined,
    clearProject: projectId === null
  })
}

function onGroupDescription({ group, description }: { group: TimerEntryGroupDto; description: string | null }) {
  mutations.batchUpdate.mutate({ ids: group.entries.map(e => e.id), description: description || '' })
}

function onGroupTags({ group, tagIds }: { group: TimerEntryGroupDto; tagIds: number[] }) {
  mutations.batchUpdate.mutate({ ids: group.entries.map(e => e.id), tagIds })
}
</script>

<template>
  <section>
    <v-alert
      v-if="isError"
      type="warning"
      variant="tonal"
      density="comfortable"
      class="mb-4"
      :text="t('reports.entries.loadError')"
    />

    <LoadingIndicator v-if="isLoading && props.uiKitDemo" />
    <v-skeleton-loader v-else-if="isLoading" type="list-item-two-line@6" class="bg-surface" />

    <EmptyState
      v-else-if="days.length === 0"
      :class="props.uiKitDemo ? 'ui-kit-empty-state' : undefined"
      :title="t('reports.entries.empty')"
      :subtitle="t('dashboard.emptySub')"
    />

    <div v-else class="days-list">
      <TimeEntryDay
        v-for="day in days"
        :key="day.date"
        :day="day"
        v-on="readOnly ? {} : {
          update: onUpdateEntry,
          'delete-entry': onDeleteEntry,
          'delete-group': onDeleteGroup,
          'update-group-project': onGroupProject,
          'update-group-description': onGroupDescription,
          'update-group-tags': onGroupTags
        }"
      />
    </div>

    <div v-if="pageCount > 1" class="d-flex justify-center mt-4">
      <v-pagination v-model="page" :length="pageCount" :total-visible="5" :class="props.uiKitDemo ? 'ui-kit-report-pagination' : undefined" />
    </div>
  </section>
</template>

<style scoped>
.days-list {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.empty-state:not(.ui-kit-empty-state) {
  text-align: center;
  padding: 3rem 2rem;
  color: var(--ui-kit-text-secondary);
  background: var(--ui-kit-surface);
  border: 1px dashed var(--ui-kit-border);
  border-radius: 12px;
}
</style>
