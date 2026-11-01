import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import type { InstanceConfigResponse } from '@/modules/auth/types'

// Публичные настройки инстанса для экранов входа и регистрации (запрашиваются до авторизации)
export function useInstanceConfig() {
  const { data, isPending, isSuccess } = useQuery({
    queryKey: ['instance-config'],
    queryFn: async () => {
      const res = await api.get<InstanceConfigResponse>('/config')
      return res.data
    },
    staleTime: 5 * 60 * 1000
  })

  // Пока настройки не получены или запрос не удался, регистрацию считаем открытой: решение всё равно за бэкендом
  const isRegistrationClosed = computed(() => isSuccess.value && data.value?.registrationEnabled === false)
  const allowedEmailDomains = computed(() => data.value?.registrationAllowedDomains ?? [])

  return { isPending, isRegistrationClosed, allowedEmailDomains }
}
