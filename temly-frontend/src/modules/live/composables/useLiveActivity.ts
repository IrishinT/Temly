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
    // Включаем, только если мы в командном пространстве
    enabled: computed(() => !!workspaceStore.activeWorkspaceId && !workspaceStore.isCurrentPersonal),
    
    // Автоматическое обновление каждые 15 секунд
    refetchInterval: 15_000,
    
    // Сразу обновить данные, если пользователь свернул браузер и вернулся
    refetchOnWindowFocus: true
  })

  // Клиентский поиск по имени/почте или названию задачи (чтобы не дергать бэк на каждую букву)
  const filteredMembers = computed(() => {
    let members = activityData.value?.members || []
    const query = filters.searchQuery.trim().toLowerCase()
    
    if (query) {
      members = members.filter(m => {
        const emailMatch = m.email.toLowerCase().includes(query)
        const activeTaskMatch = m.currentTimer?.description?.toLowerCase().includes(query)
        const lastTaskMatch = m.lastCompletedEntry?.description?.toLowerCase().includes(query)
        
        return emailMatch || activeTaskMatch || lastTaskMatch
      })
    }
    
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