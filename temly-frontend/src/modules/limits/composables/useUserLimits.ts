import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { UserLimitsResponse } from '../types'

// Ограничения для текущего пользователя (нужен авторизации)
export function useUserLimits(enabled: () => boolean = () => true) {
  const { data } = useQuery({
    queryKey: ['user-limits'],
    queryFn: async () => {
      const res = await api.get<UserLimitsResponse>('/limits')
      return res.data
    },
    staleTime: 5 * 60 * 1000,
    enabled: computed(enabled)
  })

  // -1 означает «без ограничения», пока ограничения не получены, ничего не запрещаем: решение всё равно за бэкендом
  const limitOf = (pick: (limits: UserLimitsResponse) => number) => computed(() => {
    if (!data.value) return null
    const limit = pick(data.value)
    return limit < 0 ? null : limit
  })

  const maxTagsPerEntry = limitOf(l => l.maxTagsPerEntry)
  // 0 тоже действует: задним числом нельзя записывать вообще
  const maxBackdateDays = limitOf(l => l.maxBackdateDays)
  const maxBatchSize = limitOf(l => l.maxBatchSize)

  return { maxTagsPerEntry, maxBackdateDays, maxBatchSize }
}
