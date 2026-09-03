import { reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import type { ReportDimension, ReportFilterState } from '../types'

export function useReportFilters() {
  const route = useRoute()
  const router = useRouter()

  // По умолчанию берем текущую неделю
  const defaultFrom = dayjs().startOf('isoWeek').toISOString()
  const defaultTo = dayjs().endOf('isoWeek').toISOString()

  const filters = reactive<ReportFilterState>({
    from: (route.query.from as string) || defaultFrom,
    to: (route.query.to as string) || defaultTo,
    searchQuery: (route.query.searchQuery as string) || '',
    projectIds: [].concat(route.query.projectIds as any || []).map(Number).filter(Boolean),
    userIds: [].concat(route.query.userIds as any || []).map(Number).filter(Boolean),
    includeWithoutProject: route.query.includeWithoutProject === 'true',
    // Дефолтная цепочка группировки
    groupBy: ([].concat(route.query.groupBy as any || ['PROJECT', 'USER', 'DESCRIPTION'])) as ReportDimension[]
  })

  // Синхронизация состояния с URL
  watch(
    filters,
    (newFilters) => {
      router.replace({
        query: {
          from: newFilters.from,
          to: newFilters.to,
          searchQuery: newFilters.searchQuery || undefined,
          projectIds: newFilters.projectIds.length ? newFilters.projectIds : undefined,
          userIds: newFilters.userIds.length ? newFilters.userIds : undefined,
          includeWithoutProject: newFilters.includeWithoutProject ? 'true' : undefined,
          groupBy: newFilters.groupBy
        }
      })
    },
    { deep: true }
  )

  return { filters }
}