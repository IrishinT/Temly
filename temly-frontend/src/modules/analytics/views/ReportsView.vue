<script setup lang="ts">
import { getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useReportFilters } from '../composables/useReportFilters'
import { useReportExport } from '../composables/useReportExport'
import { formatDurationClock } from '@/modules/tracker/utils/history'

import ReportFilterBar from '../components/filters/ReportFilterBar.vue'
import ReportPipelineBuilder from '../components/reports/ReportPipelineBuilder.vue'
import ReportSearchInput from '../components/reports/ReportSearchInput.vue'
import ReportTree from '../components/reports/ReportTree.vue'
import SharesDonutChart from '../components/charts/SharesDonutChart.vue'
import TimelineStackedChart from '../components/charts/TimelineStackedChart.vue'

import type { ReportSummaryResponse } from '../types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useReportFilters()
const { exportExcel, exportInvoice, isExporting } = useReportExport()

// Защита доступа к отчетам
const canAccess = computed(() => workspaceStore.canViewReports)

const expandAllTrigger = ref(0)
const collapseAllTrigger = ref(0)

function onExpandAll() { expandAllTrigger.value++ }
function onCollapseAll() { collapseAllTrigger.value++ }

const { data: summaryData, error: summaryError, isLoading } = useQuery({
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
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && filters.groupBy.length > 0 && canAccess.value),
  staleTime: 0,
  refetchOnMount: 'always'
})

// При ошибке старые данные не показываем, иначе они выглядят как результат нового периода
const summary = computed(() => (summaryError.value ? undefined : summaryData.value))

// 400 (ограничение периода или объёма) показываем здесь, рядом с таблицей.
// Остальные ошибки уже выводит интерцептор API
const summaryErrorMessage = computed(() => {
  const err: unknown = summaryError.value
  if (getApiErrorStatus(err) !== 400) return ''
  return getApiErrorMessage(err) || t('reports.summary.error')
})

const tableData = computed(() => summary.value?.tableData || [])
const grandTotal = computed(() => summary.value?.grandTotalSeconds || 0)

const timeline = computed(() => summary.value?.projectTimeline || [])
const clientShares = computed(() => summary.value?.clientShares || [])
const userShares = computed(() => summary.value?.userShares || [])

const canViewTeam = computed(() => workspaceStore.canViewTeamAnalytics)
const showTeamChart = computed(() => canViewTeam.value && userShares.value.length > 0)
const hasChartData = computed(() => grandTotal.value > 0)
</script>

<template>
  <div class="reports-view">
    <!-- Защитная заглушка при отсутствии прав -->
    <v-card v-if="!canAccess" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
      <v-icon icon="mdi-shield-lock-outline" size="56" color="error" class="mb-3 opacity-60" />
      <h3 class="text-h6 font-weight-bold mb-2">{{ t('live.accessDeniedTitle') }}</h3>
      <p class="text-body-2 text-medium-emphasis mb-0" style="max-width: 480px; margin: 0 auto;">
        {{ t('common.errors.accessDenied') }}
      </p>
    </v-card>

    <template v-else>
      <header class="mb-5">
        <h2 class="mb-4">{{ t('reports.title') }}</h2>
        <ReportFilterBar :filters="filters" @update:filters="Object.assign(filters, $event)" />
      </header>

      <main>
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
              <SharesDonutChart
                :client-shares="clientShares"
                mode="clients"
              />
            </v-col>

            <v-col v-if="showTeamChart" cols="12" md="6">
              <SharesDonutChart
                :user-shares="userShares"
                mode="team"
              />
            </v-col>
          </v-row>
        </section>

        <section class="mb-6">
          <div class="d-flex align-center ga-2 mb-3">
            <v-icon icon="mdi-file-tree-outline" color="#06b6d4" size="22" />
            <h3 class="text-h6 font-weight-bold mb-0">{{ t('reports.sections.details') }}</h3>
          </div>

          <ReportPipelineBuilder
            v-model="filters.groupBy"
            :is-exporting="isExporting"
            class="mb-3"
            @expand-all="onExpandAll"
            @collapse-all="onCollapseAll"
            @export="exportExcel(filters)"
            @export-invoice="exportInvoice(filters)"
          />

          <ReportSearchInput v-model="filters.searchQuery" class="mb-4" />

          <v-alert
            v-if="summaryErrorMessage"
            type="warning"
            variant="tonal"
            density="comfortable"
            class="mb-4"
            :text="summaryErrorMessage"
          />

          <ReportTree
            :roots="tableData"
            :is-loading="isLoading"
            :expand-all-trigger="expandAllTrigger"
            :collapse-all-trigger="collapseAllTrigger"
          />
        </section>
      </main>
    </template>
  </div>
</template>

<style scoped>
.reports-view { display: flex; flex-direction: column; flex: 1; }
.bg-surface { background: var(--code-bg) !important; border-color: var(--border) !important; }
.text-accent { color: var(--accent) !important; }
.font-mono { font-family: var(--mono); }
</style>
