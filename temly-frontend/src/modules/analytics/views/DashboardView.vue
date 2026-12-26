<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useDashboardFilters } from '../composables/useDashboardFilters'
import { resolveOverviewTab, type OverviewTab } from '../utils/overviewTab'
import LiveView from '@/modules/live/LiveView.vue'

import DashboardFilterBar from '../components/filters/DashboardFilterBar.vue'
import DashboardKpiCards from '../components/dashboard/DashboardKpiCards.vue'
import TimelineStackedChart from '../components/charts/TimelineStackedChart.vue'
import CumulativeAreaChart from '../components/charts/CumulativeAreaChart.vue'
import SharesDonutChart from '../components/charts/SharesDonutChart.vue'
import AveragePulseChart from '../components/charts/AveragePulseChart.vue'

import type { DashboardResponse } from '../types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useDashboardFilters()

const route = useRoute()
const router = useRouter()
const activeTab = computed<OverviewTab>(() => resolveOverviewTab(route.query.tab, workspaceStore.canViewLive))

function setTab(tab: OverviewTab) {
  router.replace({ query: { ...route.query, tab } })
}

const { data: dashboardData, isLoading, isError } = useQuery({
  queryKey: ['dashboard', workspaceStore.activeWorkspaceId, filters],
  queryFn: async () => {
    const params = { from: filters.from, to: filters.to, tz: filters.tz }
    const res = await api.get<DashboardResponse>('/dashboard', { params })
    return res.data
  },
  // Данные периода нужны только на вкладке «Период»
  enabled: computed(() => !!workspaceStore.activeWorkspaceId && activeTab.value === 'period'),
  staleTime: 0,
  refetchOnMount: 'always'
})

const isEmptyPeriod = computed(() => !dashboardData.value || dashboardData.value.summary.totalSeconds === 0)
</script>

<template>
  <div class="dashboard-view">
    <header class="mb-6">
      <h2 class="mb-4">{{ t('dashboard.title') }}</h2>
      <v-tabs
        v-if="workspaceStore.canViewLive"
        :model-value="activeTab"
        color="primary"
        class="mb-4"
        @update:model-value="setTab"
      >
        <v-tab value="live">{{ t('dashboard.tabs.live') }}</v-tab>
        <v-tab value="period">{{ t('dashboard.tabs.period') }}</v-tab>
      </v-tabs>
      <DashboardFilterBar
        v-if="activeTab === 'period'"
        :filters="filters"
        @update:filters="Object.assign(filters, $event)"
      />
    </header>

    <!-- Лайв размонтируется при уходе с вкладки: его опрос останавливается вместе с ним -->
    <LiveView v-if="activeTab === 'live'" />

    <main v-else>
      <v-card v-if="isLoading" key="loading" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
        <v-progress-circular indeterminate color="primary" size="48" class="mb-4" />
        <p class="text-medium-emphasis mb-0">{{ t('dashboard.loading') }}</p>
      </v-card>

      <v-alert v-else-if="isError" key="error" type="error" variant="tonal" class="rounded-xl border">
        {{ t('dashboard.loadError') }}
      </v-alert>

      <v-card v-else-if="isEmptyPeriod" key="empty" class="pa-12 border rounded-xl bg-surface text-center" elevation="0">
        <v-icon icon="mdi-chart-box-outline" size="56" class="text-medium-emphasis mb-3 opacity-40" />
        <h3 class="text-h6 font-weight-bold mb-2">{{ t('dashboard.empty') }}</h3>
        <p class="text-body-2 text-medium-emphasis mb-0">{{ t('dashboard.emptySub') }}</p>
      </v-card>

      <div v-else-if="dashboardData" key="content" class="dashboard-grid">
        <DashboardKpiCards :summary="dashboardData.summary" />

        <v-row>
          <v-col cols="12" lg="6"><TimelineStackedChart :timeline="dashboardData.projectTimeline" /></v-col>
          <v-col cols="12" lg="6"><CumulativeAreaChart :timeline="dashboardData.projectTimeline" /></v-col>
        </v-row>

        <v-row class="mb-4">
          <v-col cols="12" lg="6">
            <!-- Используем универсальный SharesDonutChart с локализованным заголовком -->
            <SharesDonutChart
              :title="t('dashboard.charts.distributionTitle')"
              :client-shares="dashboardData.clientShares"
              mode="clients"
            />
          </v-col>
          <v-col cols="12" lg="6"><AveragePulseChart :pulse="dashboardData.averagePulse" /></v-col>
        </v-row>
      </div>
    </main>
  </div>
</template>

<style scoped>
.dashboard-view { display: flex; flex-direction: column; flex: 1; }
.bg-surface { background: var(--ui-kit-surface) !important; border-color: var(--ui-kit-border) !important; }
</style>
