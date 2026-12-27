<script setup lang="ts">
import { computed, provide } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import TimeEntryDay from '@/modules/tracker/components/TimeEntryDay.vue'
import FormControls from '@/common/components/FormControls.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { canEditReportEntry, timeEntryContextKey, type TimeEntryContext } from '@/modules/tracker/utils/entryContext'
import { groupEntriesByDay } from '../../utils/entriesByDay'
import { useReportEntryMutations } from '../../composables/useReportEntryMutations'
import type { TimeEntryResponse, TimerEntryGroupDto, UpdateTimeEntryRequest } from '@/modules/tracker/types'
import type { ReportEntriesPage } from '../../types'

const props = defineProps<{ data?: ReportEntriesPage; isLoading: boolean; isError: boolean; readOnly?: boolean }>()
const page = defineModel<number>('page', { required: true })
const emit = defineEmits<{ (e: 'retry'): void }>()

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
    <EmptyState
      v-if="isError"
      icon="mdi-alert-circle-outline"
      :title="t('reports.entries.loadError')"
    >
      <template #actions>
        <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="emit('retry')">{{ t('common.retry') }}</BaseButton>
      </template>
    </EmptyState>

    <LoadingIndicator v-else-if="isLoading" />

    <EmptyState
      v-else-if="days.length === 0" size="section"
      :title="t('reports.entries.empty')"
      :subtitle="t('dashboard.emptySub')"
    />

    <FormControls v-else fill="light" typography="control" menu-typography="menu">
      <div class="days-list">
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
    </FormControls>

    <div v-if="pageCount > 1 && !isError" class="d-flex justify-center mt-4">
      <v-pagination v-model="page" :length="pageCount" :total-visible="5" density="compact" class="report-pagination" />
    </div>
  </section>
</template>

<style scoped>
.days-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}
.report-pagination :deep(.v-btn) {
  border-radius: var(--radius-control);
  color: var(--text-primary);
}
.report-pagination :deep(.v-pagination__item--is-active .v-btn) {
  background: var(--primary-button-fill);
  color: var(--primary-button-text);
}
</style>
