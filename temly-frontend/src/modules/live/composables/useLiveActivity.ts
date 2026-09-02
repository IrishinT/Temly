import { computed, reactive } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { TeamActivityResponse, LiveFilterState } from '../types'

export function useLiveActivity() {
  const workspaceStore = useWorkspaceStore()

  // Состояние фильтров на экране Live
  const filters = reactive<LiveFilterState>({
    projectId: null,
    searchQuery: ''
  })

  const { data: activityData, isLoading, isError } = useQuery({
    queryKey: ['team-activity', workspaceStore.activeWorkspaceId, filters.projectId],
    queryFn: async () => {
      const params: Record<string, any> = {
        tz: Intl.DateTimeFormat().resolvedOptions().timeZone
      }
      
      if (filters.projectId) {
        params.projectId = filters.projectId
      }

      const res = await api.get<TeamActivityResponse>('/team-activity', { params })
      return res.data
    },
    enabled: computed(() => !!workspaceStore.activeWorkspaceId && !workspaceStore.isCurrentPersonal),
    
    // Автоматическое обновление каждые 15 секунд
    refetchInterval: 15_000,
    refetchOnWindowFocus: true,
    
    // Игнорируем глобальный кэш приложения (30 сек)
    // Запрашиваем свежие данные с бэкенда МГНОВЕННО при каждом заходе на вкладку
    staleTime: 0,
    refetchOnMount: 'always'
  })

  // Клиентский поиск по имени/почте или названию задачи (чтобы не дергать бэк на каждую букву)
  const filteredMembers = computed(() => {
    let members = [...(activityData.value?.members || [])]
    const query = filters.searchQuery.trim().toLowerCase()
    
    // 1. Фильтрация
    if (query) {
      members = members.filter(m => {
        const emailMatch = m.email.toLowerCase().includes(query)
        const activeTaskMatch = m.currentTimer?.description?.toLowerCase().includes(query)
        const lastTaskMatch = m.lastCompletedEntry?.description?.toLowerCase().includes(query)
        
        return emailMatch || activeTaskMatch || lastTaskMatch
      })
    }
    
    // 2. Сортировка (Активные -> Пауза -> Спящие)
    members.sort((a, b) => {
      // Приоритет 1: Активный таймер
      if (a.isActive && !b.isActive) return -1
      if (!a.isActive && b.isActive) return 1

      // Приоритет 2: Есть записи за сегодня (на паузе)
      const aHasEntries = !!a.lastCompletedEntry
      const bHasEntries = !!b.lastCompletedEntry
      if (aHasEntries && !bHasEntries) return -1
      if (!aHasEntries && bHasEntries) return 1

      // Приоритет 3: У кого больше времени за сегодня (кто выше в топе)
      if (b.todayTrackedSeconds !== a.todayTrackedSeconds) {
        return b.todayTrackedSeconds - a.todayTrackedSeconds
      }

      // Приоритет 4: Алфавитный порядок по email
      return a.email.localeCompare(b.email)
    })
    
    return members
  })

  return {
    filters,
    activityData,
    filteredMembers,
    isLoading,
    isError
  }
}