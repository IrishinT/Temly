import { reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { ReportDimension, ReportFilterState } from '../types'

export function useReportFilters() {
  const route = useRoute()
  const router = useRouter()
  const workspaceStore = useWorkspaceStore()

  const defaultFrom = dayjs().startOf('isoWeek').toISOString()
  const defaultTo = dayjs().endOf('isoWeek').toISOString()

  // Если нет прав на просмотр команды, по умолчанию не включаем USER в группировку
  const defaultGroupBy: ReportDimension[] = workspaceStore.canViewTeamAnalytics
    ? ['CLIENT', 'PROJECT', 'USER', 'DESCRIPTION']
    : ['CLIENT', 'PROJECT', 'DESCRIPTION']

  const filters = reactive<ReportFilterState>({
    from: (route.query.from as string) || defaultFrom,
    to: (route.query.to as string) || defaultTo,
    searchQuery: (route.query.searchQuery as string) || '',
    clientIds: [].concat(route.query.clientIds as any || []).map(Number).filter(Boolean),
    projectIds: [].concat(route.query.projectIds as any || []).map(Number).filter(Boolean),
    tagIds: [].concat(route.query.tagIds as any || []).map(Number).filter(Boolean),
    userIds: [].concat(route.query.userIds as any || []).map(Number).filter(Boolean),
    includeWithoutProject: route.query.includeWithoutProject !== 'false',
    groupBy: ([].concat(route.query.groupBy as any || defaultGroupBy)) as ReportDimension[]
  })

  watch(
    filters,
    (newFilters) => {
      router.replace({
        query: {
          from: newFilters.from,
          to: newFilters.to,
          searchQuery: newFilters.searchQuery || undefined,
          clientIds: newFilters.clientIds.length ? newFilters.clientIds : undefined,
          projectIds: newFilters.projectIds.length ? newFilters.projectIds : undefined,
          tagIds: newFilters.tagIds.length ? newFilters.tagIds : undefined,
          userIds: newFilters.userIds.length ? newFilters.userIds : undefined,
          // По умолчанию включено, поэтому в URL пишем только выключенное состояние
          includeWithoutProject: newFilters.includeWithoutProject ? undefined : 'false',
          groupBy: newFilters.groupBy
        }
      })
    },
    { deep: true }
  )

  return { filters }
}
