import { computed, ref, watch, type Ref } from 'vue'
import { keepPreviousData, useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { ReportEntriesPage, ReportFilterState } from '../types'

const PAGE_SIZE = 25

export function useReportEntries(filters: ReportFilterState, enabled: Readonly<Ref<boolean>>) {
  const workspaceStore = useWorkspaceStore()
  // Страница в интерфейсе считается с единицы, на бэкенд уходит с нуля
  const page = ref(1)
  const query = computed(() => ({
    from: filters.from,
    to: filters.to,
    clientIds: filters.clientIds.length ? filters.clientIds : undefined,
    projectIds: filters.projectIds.length ? filters.projectIds : undefined,
    tagIds: filters.tagIds.length ? filters.tagIds : undefined,
    userIds: filters.userIds.length ? filters.userIds : undefined,
    includeWithoutProject: filters.includeWithoutProject,
    searchQuery: filters.searchQuery.trim() || undefined
  }))

  watch([() => JSON.stringify(query.value), () => workspaceStore.activeWorkspaceId, enabled], () => {
    page.value = 1
  })

  const { data, isLoading, isError, isPlaceholderData, refetch } = useQuery({
    queryKey: computed(() => ['reports-entries', workspaceStore.activeWorkspaceId, query.value, page.value] as const),
    queryFn: async ({ queryKey: [, , filter, currentPage] }) => {
      const { data } = await api.post<ReportEntriesPage>('/reports/entries', {
        ...filter,
        page: currentPage - 1,
        size: PAGE_SIZE
      })
      return data
    },
    enabled: computed(() => !!workspaceStore.activeWorkspaceId && enabled.value),
    placeholderData: keepPreviousData
  })

  const totalCount = computed(() => {
    if (isError.value || isPlaceholderData.value) return undefined
    return data.value?.page.totalElements
  })

  return { page, data, isLoading, isError, totalCount, refetch }
}
