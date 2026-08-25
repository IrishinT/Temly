import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/client'
import type { WorkspaceResponse } from '@/types/api'

export const useWorkspaceStore = defineStore('workspace', () => {
  const activeWorkspaceId = ref<number | null>(
    Number(localStorage.getItem('temly_workspace_id')) || null
  )
  const workspaces = ref<WorkspaceResponse[]>([])

  async function fetchWorkspaces() {
    const res = await api.get<WorkspaceResponse[]>('/workspaces')
    workspaces.value = res.data

    // Если текущего спейса нет в списке (например, нас удалили),
    // переключаемся на персональный или первый доступный
    if (activeWorkspaceId.value && !workspaces.value.some(w => w.id === activeWorkspaceId.value)) {
      const fallback = workspaces.value.find(w => w.isPersonal) || workspaces.value[0]
      if (fallback) setActiveWorkspace(fallback.id)
    }
  }

  function setActiveWorkspace(id: number) {
    activeWorkspaceId.value = id
    localStorage.setItem('temly_workspace_id', id.toString())
  }

  function clear() {
    activeWorkspaceId.value = null
    workspaces.value = []
    localStorage.removeItem('temly_workspace_id')
  }

  return { activeWorkspaceId, workspaces, fetchWorkspaces, setActiveWorkspace, clear }
})