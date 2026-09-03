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
import ReportSharesDonut from './components/ReportSharesDonut.vue'
import TimelineStackedChart from '@/modules/dashboard/components/TimelineStackedChart.vue'
import ReportSearchInput from './components/ReportSearchInput.vue'
import type { ReportSummaryResponse } from './types'
import type { DashboardResponse } from '@/modules/dashboard/types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useReportFilters()
const { exportExcel, isExporting } = useReportExport()

// 1. Запрос дерева сводного отчета
const { data: summaryData, isLoading: isSummaryLoading } = useQuery({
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
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && filters.groupBy.length > 0),
  staleTime: 0,
  refetchOnMount: 'always'
})

// 2. Запрос аналитики для графиков с правильной передачей массивов
const { data: rawDashboardData, isLoading: isChartsLoading } = useQuery({
  queryKey: ['reports-charts', workspaceStore.activeWorkspaceId, filters.from, filters.to, filters.projectIds, filters.userIds],
  queryFn: async () => {
    const params: Record<string, any> = {
      from: filters.from,
      to: filters.to,
      tz: Intl.DateTimeFormat().resolvedOptions().timeZone,
    }
    if (filters.projectIds.length) params.projectId = filters.projectIds
    if (filters.userIds.length) params.userId = filters.userIds

    const res = await api.get<DashboardResponse>('/dashboard', {
      params,
      // Исправляем сериализацию массивов (projectId=1&projectId=2 вместо projectId[]=1)
      paramsSerializer: {
        indexes: null
      }
    })
    return res.data
  },
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && !!filters.from && !!filters.to),
  staleTime: 0,
  refetchOnMount: 'always'
})

// Клиентская фильтрация данных графиков (для 100% гарантии точности с фильтром проектов)
const filteredTimeline = computed(() => {
  if (!rawDashboardData.value) return []
  if (filters.projectIds.length === 0) return rawDashboardData.value.timeline

  return rawDashboardData.value.timeline.map(day => ({
    ...day,
    projectBreakdown: day.projectBreakdown.filter(p => 
      p.projectId !== null && filters.projectIds.includes(p.projectId)
    )
  }))
})

const filteredProjectShares = computed(() => {
  if (!rawDashboardData.value) return []
  if (filters.projectIds.length === 0) return rawDashboardData.value.projectShares

  return rawDashboardData.value.projectShares.filter(s => 
    s.projectId !== null && filters.projectIds.includes(s.projectId)
  )
})

const roots = computed(() => summaryData.value?.roots || [])
const grandTotal = computed(() => summaryData.value?.grandTotalSeconds || 0)
const totalEntries = computed(() => summaryData.value?.totalEntriesCount || 0)

const canViewTeam = computed(() => !workspaceStore.isCurrentPersonal && workspaceStore.canManageWorkspace)
const hasChartData = computed(() => grandTotal.value > 0)
</script>

<template>
  <div class="reports-view">
    <header class="mb-5">
      <h2 class="mb-4">{{ t('reports.title') }}</h2>
      
      <!-- 1. Панель фильтров периода, проектов и сотрудников -->
      <ReportFilterBar :filters="filters" />
    </header>

    <main>
      <!-- АНАЛИТИКА И ГРАФИКИ -->
      <section v-if="hasChartData" class="mb-8">
        <div class="d-flex align-center ga-2 mb-3">
          <v-icon icon="mdi-chart-timeline-variant" color="primary" size="22" />
          <h3 class="text-h6 font-weight-bold mb-0">{{ t('reports.sections.analytics') }}</h3>
        </div>

        <v-row>
          <!-- Сложенный таймлайн -->
          <v-col cols="12" lg="8" md="7">
            <TimelineStackedChart :timeline="filteredTimeline" />
          </v-col>

          <!-- Круговая диаграмма с переключателем -->
          <v-col cols="12" lg="4" md="5">
            <ReportSharesDonut
              :project-shares="filteredProjectShares"
              :team-workload="rawDashboardData?.teamWorkload || []"
              :can-view-team="canViewTeam"
            />
          </v-col>
        </v-row>
      </section>

      <!-- ДЕТАЛИЗАЦИЯ И ДЕРЕВО ОТЧЕТА -->
      <section class="mb-6">
        <div class="d-flex align-center ga-2 mb-3">
          <v-icon icon="mdi-file-tree-outline" color="#06b6d4" size="22" />
          <h3 class="text-h6 font-weight-bold mb-0">{{ t('reports.sections.details') }}</h3>
        </div>

        <!-- Конструктор группировки и панель поиска-->
        <ReportPipelineBuilder v-model="filters.groupBy" class="mb-3" />

        <ReportSearchInput v-model="filters.searchQuery" class="mb-4" />

        <!-- Дерево задач и выгрузка в Excel -->
        <ReportTree
          :roots="roots"
          :grand-total-seconds="grandTotal"
          :total-entries-count="totalEntries"
          :is-loading="isSummaryLoading || isChartsLoading"
          :is-exporting="isExporting"
          @export="exportExcel(filters)"
        />
      </section>
    </main>
  </div>
</template>

<style scoped>
.reports-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.min-w-0 {
  min-width: 0;
}

.search-wrapper {
  width: 100%;
  max-width: 320px;
  min-width: 240px;
}
</style>