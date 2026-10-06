import { computed, reactive } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { TeamActivityResponse, LiveFilterState } from '../types'
import type { ProjectResponse } from '@/modules/projects/types'

export function useLiveActivity() {
  const workspaceStore = useWorkspaceStore()

  // Состояние фильтров на экране Live
  const filters = reactive<LiveFilterState>({
    clientId: null,
    projectId: null,
    searchQuery: ''
  })

  // Загружаем список проектов для клиентской фильтрации сотрудников по клиенту
  const { data: projects } = useQuery({
    queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
    queryFn: async () => {
      const res = await api.get<ProjectResponse[]>('/projects?includeArchived=true')
      return res.data
    },
    enabled: computed(() => !!workspaceStore.activeWorkspaceId && workspaceStore.canViewLive),
  })

  const { data: activityData, isLoading, isError } = useQuery({
    queryKey: [
      'team-activity',
      workspaceStore.activeWorkspaceId,
      computed(() => filters.clientId),
      computed(() => filters.projectId)
    ],
    queryFn: async () => {
      const params: Record<string, any> = {
        tz: Intl.DateTimeFormat().resolvedOptions().timeZone
      }
      
      if (filters.clientId) {
        params.clientId = filters.clientId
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
    staleTime: 0,
    refetchOnMount: 'always'
  })

  // Фильтрация и сортировка сотрудников
  const filteredMembers = computed(() => {
    let members = [...(activityData.value?.members || [])]
    const query = filters.searchQuery.trim().toLowerCase()
    
    // 1. Фильтрация по конкретному проекту
    if (filters.projectId) {
      members = members.filter((m) => {
        const activePid = m.currentTimer?.projectId
        const lastPid = m.lastCompletedEntry?.projectId
        return activePid === filters.projectId || lastPid === filters.projectId
      })
    } 
    // 2. Фильтрация по клиенту (все проекты этого клиента)
    else if (filters.clientId) {
      const clientProjectIds = new Set(
        projects.value
          ?.filter((p) => p.clientId === filters.clientId)
          .map((p) => p.id) || []
      )
      members = members.filter((m) => {
        const activePid = m.currentTimer?.projectId
        const lastPid = m.lastCompletedEntry?.projectId
        return (
          (activePid && clientProjectIds.has(activePid)) ||
          (lastPid && clientProjectIds.has(lastPid))
        )
      })
    }

    // 3. Поиск по имени/почте или названию задачи
    if (query) {
      members = members.filter((m) => {
        const emailMatch = m.email.toLowerCase().includes(query)
        const activeTaskMatch = m.currentTimer?.description?.toLowerCase().includes(query)
        const lastTaskMatch = m.lastCompletedEntry?.description?.toLowerCase().includes(query)
        
        return emailMatch || activeTaskMatch || lastTaskMatch
      })
    }
    
    // 4. Сортировка: Активные -> Пауза -> Спящие
    members.sort((a, b) => {
      if (a.isActive && !b.isActive) return -1
      if (!a.isActive && b.isActive) return 1

      const aHasEntries = !!a.lastCompletedEntry
      const bHasEntries = !!b.lastCompletedEntry
      if (aHasEntries && !bHasEntries) return -1
      if (!aHasEntries && bHasEntries) return 1

      if (b.todayTrackedSeconds !== a.todayTrackedSeconds) {
        return b.todayTrackedSeconds - a.todayTrackedSeconds
      }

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