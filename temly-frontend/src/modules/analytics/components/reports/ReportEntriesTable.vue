<script setup lang="ts">
import { computed, provide, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { keepPreviousData, useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import TimeEntryDay from '@/modules/tracker/components/TimeEntryDay.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { canEditReportEntry, timeEntryContextKey, type TimeEntryContext } from '@/modules/tracker/utils/entryContext'
import { groupEntriesByDay } from '../../utils/entriesByDay'
import { useReportEntryMutations } from '../../composables/useReportEntryMutations'
import type { TimeEntryResponse, TimerEntryGroupDto, UpdateTimeEntryRequest } from '@/modules/tracker/types'
import type { ReportFilterState } from '../../types'

// Страница Spring Data в режиме VIA_DTO
interface ReportEntriesPage {
  content: TimeEntryResponse[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

const PAGE_SIZE = 25

const props = defineProps<{ filters: ReportFilterState }>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

// Страница в интерфейсе считается с единицы, на бэкенд уходит с нуля
const page = ref(1)

// Фильтры запроса без пагинации: при их изменении возвращаемся на первую страницу
const query = computed(() => ({
  from: props.filters.from,
  to: props.filters.to,
  clientIds: props.filters.clientIds.length ? props.filters.clientIds : undefined,
  projectIds: props.filters.projectIds.length ? props.filters.projectIds : undefined,
  tagIds: props.filters.tagIds.length ? props.filters.tagIds : undefined,
  userIds: props.filters.userIds.length ? props.filters.userIds : undefined,
  includeWithoutProject: props.filters.includeWithoutProject,
  searchQuery: props.filters.searchQuery.trim() || undefined
}))

watch(() => JSON.stringify(query.value), () => {
  page.value = 1
})

const { data, isLoading, isError } = useQuery({
  queryKey: computed(() => ['reports-entries', workspaceStore.activeWorkspaceId, query.value, page.value]),
  queryFn: async () => {
    const res = await api.post<ReportEntriesPage>('/reports/entries', {
      ...query.value,
      page: page.value - 1,
      size: PAGE_SIZE
    })
    return res.data
  },
  enabled: computed(() => !!workspaceStore.activeWorkspaceId),
  placeholderData: keepPreviousData
})

const totalCount = computed(() => data.value?.page.totalElements ?? 0)
const pageCount = computed(() => Math.max(1, data.value?.page.totalPages ?? 1))

// Группы считаются на странице: группа или день, разорванные границей страницы, появятся двумя частями
const days = computed(() => groupEntriesByDay(data.value?.content ?? []))

// Права по записи: OWNER и ADMIN правят любые записи (TIME_ENTRIES_MANAGE_ALL на бэкенде),
// остальные — только свои. Список не блокируем целиком: разворачивание групп доступно всем
const authStore = useAuthStore()
provide(timeEntryContextKey, computed<TimeEntryContext>(() => ({
  mode: 'report',
  canDelete: true,
  canEditUser: ownerId => canEditReportEntry(workspaceStore.canManageAllEntries, authStore.user?.id, ownerId)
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

    <div class="text-caption text-medium-emphasis mb-2">
      {{ t('reports.entries.total', { count: totalCount }) }}
    </div>

    <v-skeleton-loader v-if="isLoading" type="list-item-two-line@6" class="bg-surface" />

    <EmptyState
      v-else-if="days.length === 0"
      :title="t('reports.entries.empty')"
      :subtitle="t('dashboard.emptySub')"
    />

    <div v-else class="days-list">
      <TimeEntryDay
        v-for="day in days"
        :key="day.date"
        :day="day"
        @update="onUpdateEntry"
        @delete-entry="onDeleteEntry"
        @delete-group="onDeleteGroup"
        @update-group-project="onGroupProject"
        @update-group-description="onGroupDescription"
        @update-group-tags="onGroupTags"
      />
    </div>

    <div v-if="pageCount > 1" class="d-flex justify-center mt-4">
      <v-pagination v-model="page" :length="pageCount" :total-visible="5" />
    </div>
  </section>
</template>

<style scoped>
.days-list {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}
.empty-state {
  text-align: center;
  padding: 3rem 2rem;
  color: var(--text);
  background: var(--code-bg);
  border: 1px dashed var(--border);
  border-radius: 12px;
}
</style>
