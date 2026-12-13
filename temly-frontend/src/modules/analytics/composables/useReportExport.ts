import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { getApiErrorData, getApiErrorStatus } from '@/common/api/errors'
import { useNotificationStore } from '@/common/stores/notification'
import type { ReportExportHistoryItem, ReportExportSettings, ReportFilterState } from '../types'

const XLSX_TYPE = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'

export function useReportExport() {
  const isExporting = ref(false)
  const downloadingId = ref<number | null>(null)
  const notify = useNotificationStore()
  const { t } = useI18n()

  // Фильтры отчёта, общие для обоих файлов
  function buildFilterPayload(filters: ReportFilterState) {
    return {
      from: filters.from,
      to: filters.to,
      tz: Intl.DateTimeFormat().resolvedOptions().timeZone,
      clientIds: filters.clientIds.length ? filters.clientIds : undefined,
      projectIds: filters.projectIds.length ? filters.projectIds : undefined,
      tagIds: filters.tagIds.length ? filters.tagIds : undefined,
      userIds: filters.userIds.length ? filters.userIds : undefined,
      searchQuery: filters.searchQuery.trim() || undefined,
      includeWithoutProject: filters.includeWithoutProject
    }
  }

  // Скачивание файла через временную ссылку
  function downloadBlob(data: BlobPart, fileName: string) {
    const blob = new Blob([data], { type: XLSX_TYPE })
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', fileName)
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  }

  // При responseType: 'blob' ошибка приходит как Blob с JSON внутри, поэтому текст читаем отдельно
  async function readErrorMessage(err: unknown, fallback: string): Promise<string> {
    const data = getApiErrorData<unknown>(err)
    if (data instanceof Blob) {
      try {
        const json = JSON.parse(await data.text())
        if (json?.message) return json.message
      } catch {
        // ответ не JSON — показываем общий текст
      }
      return fallback
    }
    if (typeof data === 'object' && data !== null && 'message' in data && typeof data.message === 'string' && data.message) {
      return data.message
    }
    return fallback
  }

  function periodSuffix(filters: ReportFilterState) {
    const fromDate = dayjs(filters.from).format('YYYY-MM-DD')
    const toDate = dayjs(filters.to).format('YYYY-MM-DD')
    return `${fromDate}_${toDate}`
  }

  async function exportExcel(filters: ReportFilterState, settings: ReportExportSettings) {
    isExporting.value = true
    try {
      const res = await api.post(
        '/reports/export/excel',
        { ...buildFilterPayload(filters), settings },
        { responseType: 'blob', timeout: 120000 }
      )
      const disposition = res.headers['content-disposition']
      const fileName = typeof disposition === 'string' ? disposition.match(/filename="([^"]+)"/i)?.[1] : undefined
      downloadBlob(res.data, fileName ?? 'temly-report.xlsx')
      notify.success(t('reports.export.success'))
      return true
    } catch (err: unknown) {
      notify.error(await readErrorMessage(err, t('reports.export.error')))
      return false
    } finally {
      isExporting.value = false
    }
  }

  // Счёт по проектам и описаниям. Группировка фиксирована на бэкенде, groupBy не передаём
  async function exportInvoice(filters: ReportFilterState) {
    isExporting.value = true
    try {
      const res = await api.post(
        '/reports/invoice-estimate/excel',
        buildFilterPayload(filters),
        { responseType: 'blob', timeout: 120000 }
      )
      downloadBlob(res.data, `temly-invoice-${periodSuffix(filters)}.xlsx`)
      notify.success(t('reports.export.invoiceSuccess'))
    } catch (err: unknown) {
      notify.error(await readErrorMessage(err, t('reports.export.invoiceError')))
    } finally {
      isExporting.value = false
    }
  }

  async function downloadSavedExport(item: ReportExportHistoryItem) {
    if (downloadingId.value !== null) return
    downloadingId.value = item.id
    try {
      const { data } = await api.get<Blob>(`/reports/exports/${item.id}/download`, {
        responseType: 'blob',
        timeout: 120000
      })
      downloadBlob(data, item.fileName)
    } catch (err: unknown) {
      const status = getApiErrorStatus(err)
      const message = status === 404
        ? t('reports.exportHistory.unavailable')
        : await readErrorMessage(err, t('reports.exportHistory.downloadError'))
      notify.error(message)
      return status
    } finally {
      downloadingId.value = null
    }
  }

  return { exportExcel, exportInvoice, downloadSavedExport, isExporting, downloadingId }
}
