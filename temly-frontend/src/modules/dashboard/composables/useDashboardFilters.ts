import { reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import type { DashboardFilterState } from '../types'

export function useDashboardFilters() {
  const route = useRoute()
  const router = useRouter()

  // По умолчанию берем текущий месяц
  const defaultFrom = dayjs().startOf('month').toISOString()
  const defaultTo = dayjs().endOf('month').toISOString()

  const filters = reactive<DashboardFilterState>({
    from: (route.query.from as string) || defaultFrom,
    to: (route.query.to as string) || defaultTo,
    tz: Intl.DateTimeFormat().resolvedOptions().timeZone,
    projectIds: [].concat(route.query.projectIds as any || []).map(Number).filter(Boolean),
    userIds: [].concat(route.query.userIds as any || []).map(Number).filter(Boolean)
  })

  // Синхронизация состояния с URL
  watch(
    filters,
    (newFilters) => {
      router.replace({
        query: {
          from: newFilters.from,
          to: newFilters.to,
          projectIds: newFilters.projectIds.length ? newFilters.projectIds : undefined,
          userIds: newFilters.userIds.length ? newFilters.userIds : undefined
        }
      })
    },
    { deep: true }
  )

  return { filters }
}