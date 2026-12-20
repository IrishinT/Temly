import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '@/common/api/client'
import type { WorkspaceResponse, CreateWorkspaceRequest } from '@/modules/workspace/types'

export const useWorkspaceStore = defineStore('workspace', () => {
  const activeWorkspaceId = ref<number | null>(
    Number(localStorage.getItem('temly_workspace_id')) || null
  )
  const workspaces = ref<WorkspaceResponse[]>([])

  // --- Вычисляемые свойства текущего пространства ---
  const currentWorkspace = computed(() =>
    workspaces.value.find((w) => w.id === activeWorkspaceId.value) || null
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

  // Базовые проверки ролей
  const isOwner = computed(() => currentRole.value === 'OWNER')
  const isAdmin = computed(() => currentRole.value === 'ADMIN')
  const isManager = computed(() => currentRole.value === 'MANAGER')
  const hasPermission = (permission: string) => currentWorkspace.value?.permissions?.includes(permission) ?? false
  const canViewTimeEntryAudit = computed(() => hasPermission('TIME_ENTRY_AUDIT_VIEW'))
  const canViewWorkspaceJournal = computed(() => hasPermission('WORKSPACE_ACTIVITY_VIEW'))

  // Легаси-флаг (оставлен для совместимости там, где еще не успели заменить)
  const canManageWorkspace = computed(() => isOwner.value || isAdmin.value)

  // --- НОВАЯ ГРАНУЛЯРНАЯ МАТРИЦА ПРАВ (RBAC) ---

  // 1. Настройки: Переименование
  const canManageWorkspaceSettings = computed(() =>
    !isCurrentPersonal.value && (isOwner.value || isAdmin.value)
  )

  // Настройки: Реквизиты и валюта (доступны и в личном пространстве, там пользователь OWNER)
  const canEditRequisites = computed(() => isOwner.value || isAdmin.value)

  // Защита данных: правка и удаление записей старше срока блокировки (право TIME_LOCK_OVERRIDE на бэкенде)
  const canOverrideTimeLock = computed(() => isOwner.value || isAdmin.value)

  // Правка и удаление чужих записей в отчётах (право TIME_ENTRIES_MANAGE_ALL на бэкенде)
  const canManageAllEntries = computed(() => isOwner.value || isAdmin.value)

  // Почасовые ставки: видят RATES_VIEW (OWNER, ADMIN, MANAGER), меняют RATES_MANAGE (OWNER, ADMIN)
  const canViewRates = computed(() => isOwner.value || isAdmin.value || isManager.value)
  const canManageRates = computed(() => isOwner.value || isAdmin.value)

  // 2. Команда: Приглашение участников, управление ролями и кик
  const canManageMembers = computed(() =>
    !isCurrentPersonal.value && (isOwner.value || isAdmin.value)
  )

  // 3. Справочники: Управление проектами, клиентами и глобальными тегами
  const canManageEntities = computed(() =>
    isOwner.value || isAdmin.value || isManager.value
  )

  // 4. Лайв-мониторинг: Доступ к /live
  const canViewLive = computed(() =>
    !isCurrentPersonal.value && (isOwner.value || isAdmin.value || isManager.value)
  )

  // 5. Аналитика: Просмотр чужих дашбордов и командных отчетов
  const canViewTeamAnalytics = computed(() =>
    !isCurrentPersonal.value && (isOwner.value || isAdmin.value || isManager.value)
  )

  const canViewReports = computed(() =>
    isCurrentPersonal.value || isOwner.value || isAdmin.value || isManager.value
  )

  // 6. Опасная зона: Удаление пространства
  const canDeleteWorkspace = computed(() =>
    !isCurrentPersonal.value && isOwner.value
  )

  // 7. Опасная зона: Передача владения
  const canTransferOwnership = computed(() =>
    !isCurrentPersonal.value && isOwner.value
  )

  // 8. Опасная зона: Выход из пространства
  const canLeaveWorkspace = computed(() =>
    !isCurrentPersonal.value && !isOwner.value
  )

  // --------------------------------------------------

  async function fetchWorkspaces() {
    const res = await api.get<WorkspaceResponse[]>('/workspaces')
    workspaces.value = res.data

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

    await fetchWorkspaces()
    setActiveWorkspace(res.data.id)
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
    isCurrentPersonal,
    currentRole,
    isOwner,
    isAdmin,
    isManager,
    hasPermission,
    canViewTimeEntryAudit,
    canViewWorkspaceJournal,
    canManageWorkspace,
    // RBAC
    canManageWorkspaceSettings,
    canEditRequisites,
    canOverrideTimeLock,
    canManageAllEntries,
    canViewRates,
    canManageRates,
    canManageMembers,
    canManageEntities,
    canViewLive,
    canViewTeamAnalytics,
    canDeleteWorkspace,
    canTransferOwnership,
    canLeaveWorkspace,
    canViewReports,
    // Actions
    fetchWorkspaces,
    setActiveWorkspace,
    createWorkspace,
    clear
  }
})
