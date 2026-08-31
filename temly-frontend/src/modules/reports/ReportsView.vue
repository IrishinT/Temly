<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useReportFilters } from './composables/useReportFilters'
import { useReportExport } from './composables/useReportExport'
import ReportFilterBar from './components/ReportFilterBar.vue'
import ReportPipelineBuilder from './components/ReportPipelineBuilder.vue'
import ReportTree from './components/ReportTree.vue'
import type { ReportSummaryResponse } from './types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useReportFilters()
const { exportExcel, isExporting } = useReportExport()

const { data: summaryData, isLoading } = useQuery({
  queryKey: ['reports-summary', workspaceStore.activeWorkspaceId, filters],
  queryFn: async () => {
    const payload = {
      from: filters.from,
      to: filters.to,
      tz: Intl.DateTimeFormat().resolvedOptions().timeZone,
      projectIds: filters.projectIds.length ? filters.projectIds : undefined,
      userIds: filters.userIds.length ? filters.userIds : undefined,
      searchQuery: filters.searchQuery.trim() || undefined,
      includeWithoutProject: filters.includeWithoutProject,
      groupBy: filters.groupBy
    }
    const res = await api.post<ReportSummaryResponse>('/reports/summary', payload)
    return res.data
  },
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && filters.groupBy.length > 0)
})

const roots = computed(() => summaryData.value?.roots || [])
const grandTotal = computed(() => summaryData.value?.grandTotalSeconds || 0)
const totalEntries = computed(() => summaryData.value?.totalEntriesCount || 0)

</script>

<template>
  <div class="reports-view">
    <header class="mb-6">
      <h2 class="mb-4">{{ t('reports.title') }}</h2>
      
      <!-- Панель фильтров -->
      <ReportFilterBar :filters="filters" class="mb-3" />

      <!-- Конструктор цепочки группировки -->
      <ReportPipelineBuilder v-model="filters.groupBy" class="mb-6" />
    </header>

    <main>
      <ReportTree
        :roots="roots"
        :grand-total-seconds="grandTotal"
        :total-entries-count="totalEntries"
        :is-loading="isLoading"
        :is-exporting="isExporting"
        @export="exportExcel(filters)"
      />
    </main>
  </div>
</template>

<style scoped>
.reports-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}
</style>