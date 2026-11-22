import { useI18n } from 'vue-i18n'
import { useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { getApiErrorMessage } from '@/common/api/errors'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { useNotificationStore } from '@/common/stores/notification'
import type { BatchDeleteRequest, BatchUpdateRequest, UpdateTimeEntryRequest } from '@/modules/tracker/types'

/**
 * Правка и удаление записей из отчётов (в том числе чужих, для OWNER и ADMIN).
 * Оптимистичного обновления нет: после успеха список и сводка перечитываются.
 */
export function useReportEntryMutations() {
  const queryClient = useQueryClient()
  const notify = useNotificationStore()
  const { t } = useI18n()

  function refresh() {
    queryClient.invalidateQueries({ queryKey: ['reports-entries'] })
    queryClient.invalidateQueries({ queryKey: ['reports-summary'] })
  }

  function onError(err: unknown) {
    notify.error(getApiErrorMessage(err) || t('tracker.entrySaveError'))
    refreshAfterApiError(queryClient, err)
    refresh()
  }

  const updateEntry = useMutation({
    mutationFn: ({ id, data }: { id: number; data: UpdateTimeEntryRequest }) => api.put(`/timer/${id}`, data),
    onSuccess: refresh,
    onError
  })

  const deleteEntry = useMutation({
    mutationFn: (id: number) => api.delete(`/timer/${id}`),
    onSuccess: refresh,
    onError
  })

  const batchUpdate = useMutation({
    mutationFn: (payload: BatchUpdateRequest) => api.patch('/timer/batch-update', payload),
    onSuccess: refresh,
    onError
  })

  const batchDelete = useMutation({
    mutationFn: (payload: BatchDeleteRequest) => api.post('/timer/batch-delete', payload),
    onSuccess: refresh,
    onError
  })

  return { updateEntry, deleteEntry, batchUpdate, batchDelete }
}
