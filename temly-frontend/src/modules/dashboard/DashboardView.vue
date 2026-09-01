<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useDashboardFilters } from './composables/useDashboardFilters'

import DashboardFilterBar from './components/DashboardFilterBar.vue'
import DashboardKpiCards from './components/DashboardKpiCards.vue'
import TimelineStackedChart from './components/TimelineStackedChart.vue'
import CumulativeAreaChart from './components/CumulativeAreaChart.vue'
import ProjectSharesDonut from './components/ProjectSharesDonut.vue'
import ActivityHeatmap from './components/ActivityHeatmap.vue'
import WorkScheduleChart from './components/WorkScheduleChart.vue'
import TeamWorkloadCard from './components/TeamWorkloadCard.vue'
import type { DashboardResponse } from './types'

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
const { filters } = useDashboardFilters()

// Основной запрос данных дашборда
const { data: dashboardData, isLoading, isError } = useQuery({
  queryKey: ['dashboard', workspaceStore.activeWorkspaceId, filters],
  queryFn: async () => {
    const params: Record<string, any> = {
      from: filters.from,
      to: filters.to,
      tz: filters.tz,
    }
    
    // Передаем массивы как параметры (Axios обработает их как projectId=1&projectId=2)
    if (filters.projectIds.length) params.projectId = filters.projectIds
    if (filters.userIds.length) params.userId = filters.userIds

    const res = await api.get<DashboardResponse>('/dashboard', { params })
    return res.data
  },
  enabled: computed(() => !!workspaceStore.activeWorkspaceId)
})

</script>

<template>
  <div class="dashboard-view">
    <header class="mb-6">
      <h2 class="mb-4">{{ t('sidebar.dashboard') }}</h2>
      
      <!-- Панель фильтров -->
      <DashboardFilterBar :filters="filters" />
    </header>

    <main>
      <!-- Состояние загрузки -->
      <v-card v-if="isLoading" class="pa-10 border rounded-xl bg-surface text-center" elevation="0">
        <v-progress-circular indeterminate color="primary" size="48" class="mb-4" />
        <p class="text-medium-emphasis mb-0">Собираем аналитику...</p>
      </v-card>

      <!-- Ошибка загрузки -->
      <v-alert
        v-else-if="isError"
        type="error"
        variant="tonal"
        class="rounded-xl border"
      >
        Не удалось загрузить данные дашборда.
      </v-alert>

      <!-- Основная сетка дашборда  -->
      <div v-else-if="dashboardData" class="dashboard-grid">

        <DashboardKpiCards 
          :summary="dashboardData.summary"
          :is-personal="workspaceStore.isCurrentPersonal"
        />
        
        <!-- Динамика выработки -->
        <v-row>
          <v-col cols="12" lg="6">
            <TimelineStackedChart :timeline="dashboardData.timeline" />
          </v-col>
          <v-col cols="12" lg="6">
            <CumulativeAreaChart :timeline="dashboardData.timeline" />
          </v-col>
        </v-row>

        <!-- Доли проектов и Топ задач -->
        <v-row class="mb-4">
          <v-col cols="12" :lg="workspaceStore.isCurrentPersonal ? 12 : 6">
            <ProjectSharesDonut :shares="dashboardData.projectShares" />
          </v-col>
          <v-col v-if="!workspaceStore.isCurrentPersonal" cols="12" lg="6">
            <TeamWorkloadCard :workload="dashboardData.teamWorkload" />
          </v-col>
        </v-row>

        <!--  Режим дня -->
        <v-row class="mb-4">
          <v-col cols="12" lg="6">
            <ActivityHeatmap :heatmap="dashboardData.heatmap" />
          </v-col>
          <v-col cols="12" lg="6">
            <WorkScheduleChart :schedule="dashboardData.workSchedule" />
          </v-col>
        </v-row>
      </div>
    </main>
  </div>
</template>

<style scoped>
.dashboard-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.bg-surface {
  background: var(--code-bg) !important;
  border-color: var(--border) !important;
}
</style>