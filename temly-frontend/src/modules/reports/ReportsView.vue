<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useReportFilters } from './composables/useReportFilters'
import { useReportExport } from './composables/useReportExport'
import { formatDurationClock } from '@/modules/tracker/utils/history'

import ReportFilterBar from './components/ReportFilterBar.vue'
import ReportPipelineBuilder from './components/ReportPipelineBuilder.vue'
import ReportTree from './components/ReportTree.vue'
import ReportSharesDonut from './components/ReportSharesDonut.vue'
import TimelineStackedChart from '@/modules/dashboard/components/TimelineStackedChart.vue'
import ReportSearchInput from './components/ReportSearchInput.vue'

import type { ReportSummaryResponse } from './types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useReportFilters()
const { exportExcel, isExporting } = useReportExport()

// Инкрементные счетчики-триггеры (срабатывают всегда, сколько бы раз ни нажимали)
const expandAllTrigger = ref(0)
const collapseAllTrigger = ref(0)

function onExpandAll() {
  expandAllTrigger.value++
}

function onCollapseAll() {
  collapseAllTrigger.value++
}

const { data: summaryData, isLoading } = useQuery({
  queryKey: ['reports-summary', workspaceStore.activeWorkspaceId, filters],
  queryFn: async () => {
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
    const res = await api.post<ReportSummaryResponse>('/reports/summary', payload)
    return res.data
  },
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && filters.groupBy.length > 0),
  staleTime: 0,
  refetchOnMount: 'always'
})

const tableData = computed(() => summaryData.value?.tableData || [])
const grandTotal = computed(() => summaryData.value?.grandTotalSeconds || 0)

const timeline = computed(() => summaryData.value?.projectTimeline || [])
const clientShares = computed(() => summaryData.value?.clientShares || [])
const userShares = computed(() => summaryData.value?.userShares || [])

const canViewTeam = computed(() => !workspaceStore.isCurrentPersonal && workspaceStore.canManageWorkspace)
const showTeamChart = computed(() => canViewTeam.value && userShares.value.length > 0)
const hasChartData = computed(() => grandTotal.value > 0)
</script>

<template>
  <div class="reports-view">
    <header class="mb-5">
      <h2 class="mb-4">{{ t('reports.title') }}</h2>
      <ReportFilterBar :filters="filters" />
    </header>

    <main>
      <!-- СЕКЦИЯ АНАЛИТИКИ -->
      <section v-if="hasChartData" class="mb-8">
        <div class="d-flex align-center justify-space-between flex-wrap ga-3 mb-3">
          <div class="d-flex align-center ga-2">
            <v-icon icon="mdi-chart-timeline-variant" color="primary" size="22" />
            <h3 class="text-h6 font-weight-bold mb-0">{{ t('reports.sections.analytics') }}</h3>
          </div>

          <div class="total-time-badge d-flex align-center ga-2 px-3 py-1 rounded-lg border bg-surface">
            <span class="text-caption text-medium-emphasis text-uppercase font-weight-bold">
              {{ t('reports.summary.totalTime') }}:
            </span>
            <span class="text-h6 font-weight-bold font-mono text-accent">
              {{ formatDurationClock(grandTotal) }}
            </span>
          </div>
        </div>

        <v-row>
          <v-col cols="12">
            <TimelineStackedChart :timeline="timeline" />
          </v-col>
        </v-row>

        <v-row class="mt-2">
          <v-col cols="12" :md="showTeamChart ? 6 : 12">
            <ReportSharesDonut
              :client-shares="clientShares"
              mode="clients"
            />
          </v-col>

          <v-col v-if="showTeamChart" cols="12" md="6">
            <ReportSharesDonut
              :user-shares="userShares"
              mode="team"
            />
          </v-col>
        </v-row>
      </section>

      <!-- СЕКЦИЯ ДЕТАЛИЗАЦИИ -->
      <section class="mb-6">
        <div class="d-flex align-center ga-2 mb-3">
          <v-icon icon="mdi-file-tree-outline" color="#06b6d4" size="22" />
          <h3 class="text-h6 font-weight-bold mb-0">{{ t('reports.sections.details') }}</h3>
        </div>

        <!-- Подключаем обработчики событий -->
        <ReportPipelineBuilder
          v-model="filters.groupBy"
          :is-exporting="isExporting"
          class="mb-3"
          @expand-all="onExpandAll"
          @collapse-all="onCollapseAll"
          @export="exportExcel(filters)"
        />

        <ReportSearchInput v-model="filters.searchQuery" class="mb-4" />

        <ReportTree
          :roots="tableData"
          :is-loading="isLoading"
          :expand-all-trigger="expandAllTrigger"
          :collapse-all-trigger="collapseAllTrigger"
        />
      </section>
    </main>
  </div>
</template>

<style scoped>
.reports-view { display: flex; flex-direction: column; flex: 1; }
.bg-surface { background: var(--code-bg) !important; border-color: var(--border) !important; }
.text-accent { color: var(--accent) !important; }
.font-mono { font-family: var(--mono); }
</style>