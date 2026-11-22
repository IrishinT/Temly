import { reactive, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import dayjs from 'dayjs'
import type { DashboardFilterState } from '../types'

export function useDashboardFilters() {
  const route = useRoute()
  const router = useRouter()

  const defaultFrom = dayjs().startOf('month').toISOString()
  const defaultTo = dayjs().endOf('month').toISOString()

  const filters = reactive<DashboardFilterState>({
    from: (route.query.from as string) || defaultFrom,
    to: (route.query.to as string) || defaultTo,
    tz: Intl.DateTimeFormat().resolvedOptions().timeZone
  })

  watch(
    filters,
    (newFilters) => {
      router.replace({
        query: {
          // Вкладка «Сейчас» / «Период» сохраняется при смене периода
          tab: route.query.tab,
          from: newFilters.from,
          to: newFilters.to
        }
      })
    },
    { deep: true }
  )

  return { filters }
}
