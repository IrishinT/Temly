import { computed } from 'vue'
import dayjs from 'dayjs'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useWorkspaceSettings } from '@/modules/workspace/composables/useWorkspaceSettings'

// Блокировка правок пространства: запись старше N суток нельзя менять и удалять.
// Право на обход есть у OWNER и ADMIN. Та же логика, что в WorkspaceLockPolicy на бэкенде
export function useTimeLock(enabled: () => boolean = () => true) {
  const workspaceStore = useWorkspaceStore()
  const { data: settings } = useWorkspaceSettings(enabled)

  const editLockDays = computed(() => enabled() ? settings.value?.editLockDays ?? null : null)

  function isStartLocked(startTime: string): boolean {
    if (editLockDays.value === null || workspaceStore.canOverrideTimeLock) return false
    return dayjs(startTime).isBefore(dayjs().subtract(editLockDays.value * 24, 'hour'))
  }

  return { editLockDays, isStartLocked }
}
