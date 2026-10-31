import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { UserLimitsResponse } from '../types'

// Ограничения для текущего пользователя (нужен авторизации)
export function useUserLimits() {
  const { data } = useQuery({
    queryKey: ['user-limits'],
    queryFn: async () => {
      const res = await api.get<UserLimitsResponse>('/limits')
      return res.data
    },
    staleTime: 5 * 60 * 1000
  })

  // Пока ограничения не получены, ничего не запрещаем: решение всё равно за бэкендом
  const maxTagsPerEntry = computed(() => {
    const limit = data.value?.maxTagsPerEntry
    return limit === undefined || limit < 0 ? null : limit
  })

  // 0 тоже действует: задним числом нельзя записывать вообще
  const maxBackdateDays = computed(() => {
    const limit = data.value?.maxBackdateDays
    return limit === undefined || limit < 0 ? null : limit
  })

  return { maxTagsPerEntry, maxBackdateDays }
}
