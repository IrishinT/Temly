import { computed } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import type { WorkspaceSettingsResponse } from '@/modules/workspace/types'

// Настройки текущего пространства. Общий ключ кэша: настройки, трекер и проекты видят одни данные
export function useWorkspaceSettings(enabled: () => boolean = () => true) {
  const workspaceStore = useWorkspaceStore()

  return useQuery({
    queryKey: computed(() => ['workspace-settings', workspaceStore.activeWorkspaceId]),
    queryFn: async () => {
      const res = await api.get<WorkspaceSettingsResponse>(
        `/workspaces/${workspaceStore.activeWorkspaceId}/settings`
      )
      return res.data
    },
    enabled: computed(() => enabled() && !!workspaceStore.activeWorkspaceId)
  })
}
