<script setup lang="ts">
import { getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useReportFilters } from '../composables/useReportFilters'
import { useReportExport } from '../composables/useReportExport'
import { resolveReportsTab, type ReportsTab } from '../utils/reportsTab'
import { formatDurationClock } from '@/modules/tracker/utils/history'

import ReportFilterBar from '../components/filters/ReportFilterBar.vue'
import ReportPipelineBuilder from '../components/reports/ReportPipelineBuilder.vue'
import ReportExportMenu from '../components/reports/ReportExportMenu.vue'
import ReportExportSettingsDialog from '../components/reports/ReportExportSettingsDialog.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import ReportSearchInput from '../components/reports/ReportSearchInput.vue'
import ReportTree from '../components/reports/ReportTree.vue'
import ReportEntriesTable from '../components/reports/ReportEntriesTable.vue'
import SharesDonutChart from '../components/charts/SharesDonutChart.vue'
import TimelineStackedChart from '../components/charts/TimelineStackedChart.vue'

import type { ReportExportSettings, ReportSummaryResponse } from '../types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useReportFilters()
const { exportExcel, exportInvoice, isExporting } = useReportExport()
const exportSettingsOpen = ref(false)

async function runReportExport(settings: ReportExportSettings) {
  await exportExcel(filters, settings)
  exportSettingsOpen.value = false
}

// Защита доступа к отчетам
const canAccess = computed(() => workspaceStore.canViewReports)

// Вкладки страницы: доступ к ним такой же, как к отчётам (ALL_REPORTS_VIEW)
const availableTabs: ReportsTab[] = ['summary', 'entries']
const route = useRoute()
const router = useRouter()
const activeTab = computed<ReportsTab>(() => resolveReportsTab(route.query.tab, availableTabs))

function setTab(tab: ReportsTab) {
  router.replace({ query: { ...route.query, tab } })
}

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

// Во время поиска раскрываем все группы, иначе совпадения не видно.
// При каждом новом ответе раскрываем снова: новые группы появляются только после загрузки
watch(() => filters.searchQuery.trim(), (query) => {
  if (query) onExpandAll()
})
watch(tableData, () => {
  if (filters.searchQuery.trim()) onExpandAll()
})
const grandTotal = computed(() => summary.value?.grandTotalSeconds || 0)

const timeline = computed(() => summary.value?.projectTimeline || [])
const clientShares = computed(() => summary.value?.clientShares || [])
const userShares = computed(() => summary.value?.userShares || [])

// Колонка командного графика зависит только от прав, а не от данных: иначе раскладка прыгает при поиске
const showTeamChart = computed(() => workspaceStore.canViewTeamAnalytics)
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
        <!-- Поиск рядом с остальными фильтрами: над графиками, поэтому их появление не сдвигает поле -->
        <ReportSearchInput v-model="filters.searchQuery" class="mt-3" />
      </header>

      <main>
        <section class="mb-8">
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
              <div class="chart-slot">
                <v-skeleton-loader v-if="isLoading" type="image" height="340" />
                <TimelineStackedChart v-else-if="hasChartData" :timeline="timeline" />
                <EmptyState v-else :title="t('reports.empty')" :subtitle="t('dashboard.emptySub')" min-height="340px" />
              </div>
            </v-col>
          </v-row>

          <v-row class="mt-2">
            <v-col cols="12" :md="showTeamChart ? 6 : 12">
              <div class="chart-slot">
                <v-skeleton-loader v-if="isLoading" type="image" height="340" />
                <SharesDonutChart v-else-if="hasChartData" :client-shares="clientShares" mode="clients" />
                <EmptyState v-else :title="t('reports.empty')" :subtitle="t('dashboard.emptySub')" min-height="340px" />
              </div>
            </v-col>

            <v-col v-if="showTeamChart" cols="12" md="6">
              <div class="chart-slot">
                <v-skeleton-loader v-if="isLoading" type="image" height="340" />
                <SharesDonutChart v-else-if="hasChartData" :user-shares="userShares" mode="team" />
                <EmptyState v-else :title="t('reports.empty')" :subtitle="t('dashboard.emptySub')" min-height="340px" />
              </div>
            </v-col>
          </v-row>
        </section>

        <section class="mb-6">
          <!-- Вкладки и экспорт прямо над детализацией: они переключают то, что ниже -->
          <div class="d-flex align-center justify-space-between flex-wrap ga-3 mb-4">
            <v-tabs
              :model-value="activeTab"
              color="primary"
              @update:model-value="setTab"
            >
              <v-tab value="summary">{{ t('reports.tabs.summary') }}</v-tab>
              <v-tab value="entries">{{ t('reports.tabs.entries') }}</v-tab>
            </v-tabs>

            <ReportExportMenu
              :is-exporting="isExporting"
              @export="exportSettingsOpen = true"
              @export-invoice="exportInvoice(filters)"
            />
            <ReportExportSettingsDialog
              v-model="exportSettingsOpen"
              :filters="filters"
              :is-exporting="isExporting"
              @export="runReportExport"
            />
          </div>

          <template v-if="activeTab === 'summary'">
          <ReportPipelineBuilder
            v-model="filters.groupBy"
            class="mb-3"
            @expand-all="onExpandAll"
            @collapse-all="onCollapseAll"
          />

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
          </template>

          <ReportEntriesTable v-else :filters="filters" />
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

/* Слот графика фиксированной высоты: заглушка занимает то же место, что и график */
.chart-slot { min-height: 340px; }
</style>
