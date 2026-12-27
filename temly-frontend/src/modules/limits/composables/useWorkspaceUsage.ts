import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { UsageItem, WorkspaceUsageResponse } from '../types'

// Лимит исчерпан: создавать ещё нельзя. Нет данных или лимит не задан (-1) — не блокируем
export function isUsageFull(item: UsageItem | undefined): boolean {
  return !!item && item.limit >= 0 && (item.used ?? 0) >= item.limit
}

// Заполнение шкалы в процентах. Лимит 0 означает запрет: шкала полная
export function usagePercent(item: UsageItem): number {
  if (item.limit < 0) return 0
  if (item.limit === 0) return 100
  return Math.min(100, ((item.used ?? 0) / item.limit) * 100)
}

// Занятость ресурсов текущего воркспейса. staleTime 0: данные запрашиваются заново при каждом открытии экрана,
// поэтому счётчик не показывает старые числа после изменений на других экранах
export function useWorkspaceUsage() {
  const workspaceStore = useWorkspaceStore()

  return useQuery({
    queryKey: computed(() => ['workspace-usage', workspaceStore.activeWorkspaceId]),
    queryFn: async () => {
      const res = await api.get<WorkspaceUsageResponse>('/limits/usage')
      return res.data
    },
    enabled: computed(() => !!workspaceStore.activeWorkspaceId),
    staleTime: 0
  })
}
