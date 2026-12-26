<script setup lang="ts">
import { getApiErrorMessage, getApiErrorStatus } from '@/common/api/errors'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useReportFilters } from '../composables/useReportFilters'
import { useReportEntries } from '../composables/useReportEntries'
import { useReportExport } from '../composables/useReportExport'
import { resolveReportsTab, type ReportsTab } from '../utils/reportsTab'
import { formatDurationClock } from '@/modules/tracker/utils/history'

import ReportFilterBar from '../components/filters/ReportFilterBar.vue'
import ReportPipelineBuilder from '../components/reports/ReportPipelineBuilder.vue'
import ReportExportMenu from '../components/reports/ReportExportMenu.vue'
import ReportExportSettingsDialog from '../components/reports/ReportExportSettingsDialog.vue'
import ReportExportHistory from '../components/reports/ReportExportHistory.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import ReportSearchInput from '../components/reports/ReportSearchInput.vue'
import ReportTree from '../components/reports/ReportTree.vue'
import ReportEntriesTable from '../components/reports/ReportEntriesTable.vue'
import SharesDonutChart from '../components/charts/SharesDonutChart.vue'
import TimelineStackedChart from '../components/charts/TimelineStackedChart.vue'

import type { ReportExportHistoryItem, ReportExportSettings, ReportSummaryResponse } from '../types'

const { t, n } = useI18n()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()
const { filters } = useReportFilters()
const { exportExcel, exportInvoice, downloadSavedExport, isExporting, downloadingId } = useReportExport()
const exportSettingsOpen = ref(false)

// Защита доступа к отчетам
const canAccess = computed(() => workspaceStore.canViewReports)

// Вкладки страницы: доступ к ним такой же, как к отчётам (ALL_REPORTS_VIEW)
const availableTabs: ReportsTab[] = ['summary', 'entries', 'export']
const tabIcons: Record<ReportsTab, string> = {
  summary: 'mdi-chart-bar',
  entries: 'mdi-format-list-bulleted',
  export: 'mdi-download-outline'
}
const route = useRoute()
const router = useRouter()
const activeTab = computed<ReportsTab>(() => resolveReportsTab(route.query.tab, availableTabs))

function setTab(tab: ReportsTab) {
  router.replace({ query: { ...route.query, tab } })
}

const isExportTab = computed(() => activeTab.value === 'export')
const isSummaryTab = computed(() => activeTab.value === 'summary')
const {
  page: entriesPage,
  data: entriesData,
  isLoading: isEntriesLoading,
  isError: isEntriesError,
  totalCount: entriesTotal
} = useReportEntries(filters, computed(() => canAccess.value && activeTab.value === 'entries'))

const exportHistoryKey = computed(() => ['report-exports', workspaceStore.activeWorkspaceId] as const)
const { data: exportHistory, isLoading: isHistoryLoading, isError: isHistoryError, refetch: refetchHistory } = useQuery({
  queryKey: exportHistoryKey,
  queryFn: async () => {
    const { data } = await api.get<ReportExportHistoryItem[]>('/reports/exports')
    return data
  },
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && canAccess.value && isExportTab.value),
  retry: false
})

async function runReportExport(settings: ReportExportSettings) {
  const queryKey = exportHistoryKey.value
  if (!await exportExcel(filters, settings)) return
  exportSettingsOpen.value = false
  await queryClient.cancelQueries({ queryKey, exact: true })
  await queryClient.invalidateQueries({ queryKey, exact: true })
}

async function downloadReportExport(item: ReportExportHistoryItem) {
  const queryKey = exportHistoryKey.value
  if (await downloadSavedExport(item) === 404) {
    await queryClient.invalidateQueries({ queryKey, exact: true })
  }
}

watch([activeTab, () => workspaceStore.activeWorkspaceId], () => {
  exportSettingsOpen.value = false
})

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
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && filters.groupBy.length > 0 && canAccess.value && isSummaryTab.value),
  staleTime: 0,
  refetchOnMount: 'always'
})

// При ошибке старые данные не показываем, иначе они выглядят как результат нового периода
const summary = computed(() => (summaryError.value ? undefined : summaryData.value))
const tabs = computed(() => {
  const counts: Partial<Record<ReportsTab, number>> = {
    entries: entriesTotal.value ?? summary.value?.totalEntriesCount,
    export: isHistoryError.value ? undefined : exportHistory.value?.length
  }
  return availableTabs.map(value => ({
    value,
    label: t(`reports.tabs.${value}`),
    icon: tabIcons[value],
    count: counts[value]
  }))
})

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
        <v-tabs
          :model-value="activeTab"
          :aria-label="t('reports.title')"
          class="reports-tabs mb-4"
          height="38"
          inset
          inset-padding="3"
          inset-radius="8"
          hide-slider
          @update:model-value="setTab"
        >
          <v-tab v-for="tab in tabs" :key="tab.value" :value="tab.value" class="reports-tab text-none">
            <v-icon :icon="tab.icon" size="18" />
            <span>{{ tab.label }}</span>
            <span v-if="tab.count !== undefined" class="reports-tab-count">{{ n(tab.count) }}</span>
          </v-tab>
        </v-tabs>

        <section v-if="isSummaryTab" class="mb-8">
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
          <template v-if="isExportTab">
            <div class="d-flex justify-end mb-4">
              <ReportExportMenu
                :is-exporting="isExporting"
                @export="exportSettingsOpen = true"
                @export-invoice="exportInvoice(filters)"
              />
            </div>
            <ReportExportSettingsDialog
              v-model="exportSettingsOpen"
              :filters="filters"
              :is-exporting="isExporting"
              @export="runReportExport"
            />
            <ReportExportHistory
              :key="workspaceStore.activeWorkspaceId ?? undefined"
              :items="exportHistory ?? []"
              :is-loading="isHistoryLoading"
              :is-error="isHistoryError"
              :downloading-id="downloadingId"
              @retry="refetchHistory()"
              @download="downloadReportExport"
            />
          </template>

          <template v-else-if="isSummaryTab">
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

          <ReportEntriesTable
            v-else
            v-model:page="entriesPage"
            :data="entriesData"
            :is-loading="isEntriesLoading"
            :is-error="isEntriesError"
          />
        </section>
      </main>
    </template>
  </div>
</template>

<style scoped>
.reports-view { display: flex; flex-direction: column; flex: 1; }
.bg-surface { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; }
.text-accent { color: var(--ui-kit-primary) !important; }
.font-mono { font-family: var(--v-font-body); }

.reports-tabs {
  width: fit-content;
  max-width: 100%;
  border: 1px solid var(--ui-kit-border);
  border-radius: 12px;
  background: var(--ui-kit-surface);
  box-shadow: none;
}
.reports-tab {
  min-width: 0;
  padding-inline: 12px;
  border-radius: 8px;
  color: var(--ui-kit-text-primary);
  letter-spacing: normal;
}
.reports-tab :deep(.v-btn__content) { gap: 7px; }
.reports-tab.v-tab--selected {
  background: rgba(var(--v-theme-primary), 0.14);
  color: color-mix(in srgb, var(--ui-kit-primary) 72%, var(--ui-kit-text-primary));
  font-weight: 600;
}
.reports-tab-count {
  min-width: 1.5rem;
  padding-inline: 6px;
  border-radius: 999px;
  background: rgba(var(--v-theme-on-surface), 0.10);
  color: var(--ui-kit-text-primary);
  font-size: 0.75rem;
  font-variant-numeric: tabular-nums;
  line-height: 1.25rem;
  text-align: center;
}
@media (max-width: 480px) {
  .reports-tab { padding-inline: 8px; }
  .reports-tab :deep(.v-btn__content) { gap: 5px; }
}

/* Слот графика фиксированной высоты: заглушка занимает то же место, что и график */
.chart-slot { min-height: 340px; }
</style>
