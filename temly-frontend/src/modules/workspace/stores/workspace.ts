import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/common/api/client'
import type { WorkspaceResponse, CreateWorkspaceRequest } from '@/modules/workspace/types'
import { t } from '@/common/locales'

export function getWorkspaceDisplayName(ws: WorkspaceResponse | null | undefined): string {
  if (!ws) return ''
  if (ws.isPersonal) {
    return t('workspace.personal')
  }
  return ws.name
}

export const useWorkspaceStore = defineStore('workspace', () => {
  const activeWorkspaceId = ref<number | null>(
    Number(localStorage.getItem('temly_workspace_id')) || null
  )
  const workspaces = ref<WorkspaceResponse[]>([])

  // --- Вычисляемые свойства текущего пространства ---
  const currentWorkspace = computed(() => 
    workspaces.value.find((w) => w.id === activeWorkspaceId.value) || null
  )

  const currentWorkspaceDisplayName = computed(() => 
    getWorkspaceDisplayName(currentWorkspace.value)
  )

  const sortedWorkspaces = computed(() => {
    return [...workspaces.value].sort((a, b) => {
      if (a.isPersonal) return -1
      if (b.isPersonal) return 1
      return a.name.localeCompare(b.name)
    })
  })
  
  const isCurrentPersonal = computed(() => currentWorkspace.value?.isPersonal ?? false)
  const currentRole = computed(() => currentWorkspace.value?.role ?? 'MEMBER')
  const isOwner = computed(() => currentRole.value === 'OWNER')
  const canManageWorkspace = computed(() => currentRole.value === 'OWNER' || currentRole.value === 'ADMIN')

  async function fetchWorkspaces() {
    const res = await api.get<WorkspaceResponse[]>('/workspaces')
    workspaces.value = res.data

    // Если текущего спейса нет в списке (например, нас удалили или мы вышли),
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

  async function createWorkspace(name: string) {
    const payload: CreateWorkspaceRequest = { name }
    const res = await api.post<WorkspaceResponse>('/workspaces', payload)
    
    await fetchWorkspaces() // Обновляем список
    setActiveWorkspace(res.data.id) // Сразу переключаемся на новый
    return res.data
  }

  function clear() {
    activeWorkspaceId.value = null
    workspaces.value = []
    localStorage.removeItem('temly_workspace_id')
  }

  return { 
    activeWorkspaceId, 
    workspaces, 
    sortedWorkspaces,
    currentWorkspace,
    currentWorkspaceDisplayName,
    isCurrentPersonal,
    currentRole,
    isOwner,
    canManageWorkspace,
    fetchWorkspaces, 
    setActiveWorkspace,
    createWorkspace,
    clear 
  }
})