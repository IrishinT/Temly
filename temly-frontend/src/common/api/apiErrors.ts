import type { QueryClient } from '@tanstack/vue-query'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { getApiErrorCode } from '@/common/api/errors'

export { getApiErrorMessage, getApiErrorCode, getApiErrorStatus } from '@/common/api/errors'

// Ключи кэша, которые нужно перечитать после ошибки с кодом, чтобы экран показал актуальное состояние
const KEYS_BY_CODE: Record<string, string[][]> = {
  TIME_ENTRY_LOCKED: [['workspace-settings'], ['timer-week']],
  WORKSPACE_PROJECT_DELETE_PROHIBITED: [['workspace-settings'], ['projects'], ['clients']],
  WORKSPACE_CLIENT_DELETE_PROHIBITED: [['workspace-settings'], ['projects'], ['clients']],
  ENTRY_LOCKED: [['user-limits'], ['timer-week']],
  ENTRY_TOO_OLD: [['user-limits']],
  TOO_LONG_DURATION: [['user-limits']],
  BATCH_TOO_LARGE: [['user-limits']],
  ACCESS_DENIED: [['workspace-settings'], ['members'], ['invitations']]
}

// Вызывать в onError мутаций, которые могут получить ошибку из-за устаревших данных на экране
export function refreshAfterApiError(queryClient: QueryClient, err: unknown) {
  const code = getApiErrorCode(err)
  if (!code) return

  let keys = KEYS_BY_CODE[code] ?? []
  if (code.endsWith('_LIMIT_REACHED')) keys = [['user-limits'], ['workspace-usage']]

  if (code === 'INVITATION_NOT_FOUND') {
    keys = [['invitations'], ['workspace-usage']]
  } else if (code.endsWith('_NOT_FOUND')) {
    keys = [['timer-week'], ['projects'], ['clients'], ['tags'], ['members']]
  }

  for (const queryKey of keys) {
    queryClient.invalidateQueries({ queryKey })
  }

  // Роль или доступ к пространству могли измениться: перечитываем список пространств со своей ролью
  if (code === 'ACCESS_DENIED') {
    useWorkspaceStore().fetchWorkspaces().catch(() => undefined)
  }
}
