<script setup lang="ts">
import '@/modules/analytics/components/charts/Chart.css'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute, useRouter } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import BaseButton from '@/common/components/BaseButton.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import LoadingIndicator from '@/common/components/LoadingIndicator.vue'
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

const { data: dashboardData, isLoading, isError, refetch } = useQuery({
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
      <LoadingIndicator v-if="isLoading" key="loading" />

      <EmptyState v-else-if="isError" key="error" icon="mdi-alert-circle-outline" :title="t('dashboard.loadError')">
        <template #actions>
          <BaseButton kind="outlined" prepend-icon="mdi-refresh" @click="refetch()">{{ t('common.retry') }}</BaseButton>
        </template>
      </EmptyState>

      <EmptyState v-else-if="isEmptyPeriod" key="empty" size="section" icon="mdi-chart-box-outline" :title="t('dashboard.empty')" :subtitle="t('dashboard.emptySub')" />

      <div v-else-if="dashboardData" key="content" class="dashboard-grid">
        <DashboardKpiCards :summary="dashboardData.summary" />

        <div class="chart-grid">
          <TimelineStackedChart :timeline="dashboardData.projectTimeline" />
          <CumulativeAreaChart :timeline="dashboardData.projectTimeline" />
          <SharesDonutChart :title="t('dashboard.charts.distributionTitle')" :client-shares="dashboardData.clientShares" />
          <AveragePulseChart :pulse="dashboardData.averagePulse" />
        </div>
      </div>
    </main>
  </div>
</template>
