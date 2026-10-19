import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { api } from '@/common/api/client'
import { useNotificationStore } from '@/common/stores/notification'
import type { ReportFilterState } from '../types'

export function useReportExport() {
  const isExporting = ref(false)
  const notify = useNotificationStore()
  const { t } = useI18n()

  async function exportExcel(filters: ReportFilterState) {
    isExporting.value = true
    try {
      const payload = {
        from: filters.from,
        to: filters.to,
        tz: Intl.DateTimeFormat().resolvedOptions().timeZone,
        clientIds: filters.clientIds.length ? filters.clientIds : undefined,
        projectIds: filters.projectIds.length ? filters.projectIds : undefined,
        tagIds: filters.tagIds.length ? filters.tagIds : undefined,
        userIds: filters.userIds.length ? filters.userIds : undefined,
        searchQuery: filters.searchQuery.trim() || undefined,
        includeWithoutProject: filters.includeWithoutProject,
        groupBy: filters.groupBy
      }

      const res = await api.post('/reports/export/excel', payload, {
        responseType: 'blob',
        timeout: 120000
      })

      const blob = new Blob([res.data], {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url

      const fromDate = dayjs(filters.from).format('YYYY-MM-DD')
      const toDate = dayjs(filters.to).format('YYYY-MM-DD')
      link.setAttribute('download', `temly-report-${fromDate}_${toDate}.xlsx`)

      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
      window.URL.revokeObjectURL(url)

      notify.success(t('reports.export.success'))
    } catch (err: any) {
      notify.error(err.response?.data?.message || t('reports.export.error'))
    } finally {
      isExporting.value = false
    }
  }

  return { exportExcel, isExporting }
}