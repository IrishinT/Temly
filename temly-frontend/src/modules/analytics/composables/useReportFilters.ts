import { reactive, watch } from 'vue'
import { useRoute, useRouter, type LocationQueryValue } from 'vue-router'
import dayjs from 'dayjs'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { ReportDimension, ReportFilterState } from '../types'

// Параметры из URL приходят строкой или массивом строк; пустые значения отбрасываем
function queryList(value: LocationQueryValue | LocationQueryValue[] | undefined): string[] {
  const values = Array.isArray(value) ? value : [value]
  return values.filter((v): v is string => typeof v === 'string' && v !== '')
}

function queryIds(value: LocationQueryValue | LocationQueryValue[] | undefined): number[] {
  return queryList(value).map(Number).filter(Boolean)
}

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
    clientIds: queryIds(route.query.clientIds),
    projectIds: queryIds(route.query.projectIds),
    tagIds: queryIds(route.query.tagIds),
    userIds: queryIds(route.query.userIds),
    includeWithoutProject: route.query.includeWithoutProject !== 'false',
    groupBy: (queryList(route.query.groupBy).length ? queryList(route.query.groupBy) : defaultGroupBy) as ReportDimension[]
  })

  watch(
    filters,
    (newFilters) => {
      router.replace({
        query: {
          // Вкладка не относится к фильтрам, но без неё смена фильтра переключала бы страницу на «Сводку»
          tab: route.query.tab,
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
