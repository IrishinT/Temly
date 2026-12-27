<script setup lang="ts">
import '../components/charts/Chart.css'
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
import FormControls from '@/common/components/FormControls.vue'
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
  totalCount: entriesTotal,
  refetch: refetchEntries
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

const { data: summaryData, error: summaryError, isLoading, refetch: refetchSummary } = useQuery({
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
    <EmptyState v-if="!canAccess" icon="mdi-shield-lock-outline" :title="t('live.accessDeniedTitle')" :subtitle="t('common.errors.accessDenied')" size="section" />

    <template v-else>
      <header class="mb-5">
        <h2 class="mb-4">{{ t('reports.title') }}</h2>
        <ReportFilterBar :filters="filters" @update:filters="Object.assign(filters, $event)" />
        <!-- Поиск рядом с остальными фильтрами: над графиками, поэтому их появление не сдвигает поле -->
        <FormControls fill="light" typography="control">
          <ReportSearchInput v-model="filters.searchQuery" class="mt-3" />
        </FormControls>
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

        <section v-if="isSummaryTab && hasChartData" class="mb-6">
          <div class="d-flex align-center justify-space-between ga-3 mb-3">
            <h3 class="ui-type-section-heading ma-0">{{ t('reports.sections.analytics') }}</h3>
            <div class="period-total-time d-flex ga-2">
              <span class="period-total-label">{{ t('reports.summary.totalTime') }}</span>
              <span class="period-total-value">{{ formatDurationClock(grandTotal) }}</span>
            </div>
          </div>
          <TimelineStackedChart :timeline="timeline" class="mb-4" />
          <div :class="{ 'chart-grid': showTeamChart }">
            <SharesDonutChart :client-shares="clientShares" />
            <SharesDonutChart v-if="showTeamChart" :user-shares="userShares" mode="team" />
          </div>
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

            <ReportTree
              :roots="tableData"
              :is-loading="isLoading"
              :is-error="Boolean(summaryError)"
              :error-message="summaryErrorMessage || undefined"
              :can-retry="getApiErrorStatus(summaryError) !== 400"
              :expand-all-trigger="expandAllTrigger"
              :collapse-all-trigger="collapseAllTrigger"
              @retry="refetchSummary()"
            />
          </template>

          <ReportEntriesTable
            v-else
            v-model:page="entriesPage"
            :data="entriesData"
            :is-loading="isEntriesLoading"
            :is-error="isEntriesError"
            @retry="refetchEntries()"
          />
        </section>
      </main>
    </template>
  </div>
</template>

<style scoped>
:global(html:has(.reports-view)) { scrollbar-gutter: stable; }
.reports-view { display: flex; flex-direction: column; flex: 1; }
.period-total-time { align-items: baseline; font-variant-numeric: tabular-nums; }
.period-total-label { font-size: var(--type-long-size); font-weight: 500; line-height: 1.35; color: var(--text-secondary); }
.period-total-value { font-size: var(--type-section-size); font-weight: 600; line-height: 1.35; }

.reports-tabs {
  width: fit-content;
  max-width: 100%;
  border: 1px solid var(--border);
  border-radius: var(--radius-control);
  background: var(--surface);
  box-shadow: none;
}
.reports-tab {
  min-width: 0;
  padding-inline: var(--space-3);
  border-radius: var(--radius-control);
  color: var(--text-primary);
  letter-spacing: normal;
}
.reports-tab :deep(.v-btn__content) { gap: var(--space-2); }
.reports-tab.v-tab--selected {
  background: var(--selection-bg);
  color: var(--primary);
  font-weight: 600;
}
.reports-tab-count {
  min-width: 1.5rem;
  padding-inline: 6px;
  border-radius: 999px;
  background: var(--surface-elevated);
  color: var(--text-primary);
  font-size: var(--type-caption-size);
  font-variant-numeric: tabular-nums;
  line-height: 1.25rem;
  text-align: center;
}
@media (max-width: 480px) {
  .reports-tab { padding-inline: 8px; }
  .reports-tab :deep(.v-btn__content) { gap: 5px; }
}

</style>
