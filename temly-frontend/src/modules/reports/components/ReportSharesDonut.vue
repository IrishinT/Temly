<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useProjectColors } from '@/modules/dashboard/composables/useProjectColors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { ProjectShareDto, TeamWorkloadDto } from '@/modules/dashboard/types'

const props = withDefaults(
  defineProps<{
    projectShares: ProjectShareDto[]
    teamWorkload?: TeamWorkloadDto[]
    canViewTeam?: boolean
  }>(),
  {
    projectShares: () => [],
    teamWorkload: () => [],
    canViewTeam: false
  }
)

const { t } = useI18n()
const { getProjectColor } = useProjectColors()

const viewMode = ref<'projects' | 'team'>('projects')

const hasTeamData = computed(() => props.canViewTeam && props.teamWorkload.length > 0)

const USER_COLORS = [
  '#06b6d4', '#aa3bff', '#3b82f6', '#10b981',
  '#f59e0b', '#ec4899', '#8b5cf6', '#f97316'
]

const chartOption = computed(() => {
  let data: any[] = []

  if (viewMode.value === 'projects') {
    data = props.projectShares.map(s => ({
      value: s.totalSeconds,
      name: s.projectName || t('reports.summary.noProject'),
      itemStyle: { color: getProjectColor(s.projectId) },
      percentage: s.percentage
    }))
  } else {
    data = props.teamWorkload.map((u, index) => ({
      value: u.totalSeconds,
      name: u.userEmail.split('@')[0],
      fullName: u.userEmail,
      itemStyle: { color: USER_COLORS[index % USER_COLORS.length] },
      percentage: u.percentage
    }))
  }

  return {
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: any) => {
        const title = p.data.fullName || p.name
        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                  ${p.marker} <span style="font-weight:bold;">${title}</span>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(p.data.value)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span>${t('dashboard.charts.share')}</span> <b>${p.data.percentage}%</b>
                </div>`
      }
    },
    legend: {
      type: 'scroll',
      orient: 'horizontal',
      bottom: '0%',
      left: 'center',
      textStyle: { color: 'rgba(255,255,255,0.7)' },
      pageTextStyle: { color: '#fff' },
      pageIconColor: '#aa3bff'
    },
    series: [
      {
        name: viewMode.value === 'projects' ? 'Projects' : 'Team',
        type: 'pie',
        radius: ['48%', '74%'],
        center: ['50%', '42%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 6,
          borderColor: '#20222c',
          borderWidth: 3
        },
        label: { show: false },
        emphasis: { scale: true, scaleSize: 6 },
        data
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4 d-flex flex-column h-100" elevation="0">
    <!-- Шапка карточки -->
    <div class="d-flex align-center justify-space-between flex-wrap ga-2 mb-2">
      <div class="d-flex align-center ga-2">
        <v-icon
          :icon="viewMode === 'projects' ? 'mdi-chart-donut' : 'mdi-account-group'"
          :color="viewMode === 'projects' ? '#06b6d4' : '#aa3bff'"
          size="22"
        />
        <span class="text-subtitle-1 font-weight-bold text-h">
          {{ viewMode === 'projects' ? t('reports.charts.projectsShare') : t('reports.charts.teamWorkload') }}
        </span>
      </div>

      <!-- Аккуратный Segmented Control -->
      <div v-if="hasTeamData" class="segmented-control">
        <button
          type="button"
          class="segmented-btn"
          :class="{ 'is-active': viewMode === 'projects' }"
          @click="viewMode = 'projects'"
        >
          <v-icon icon="mdi-folder-outline" size="14" />
          <span>{{ t('reports.dimensions.project') }}</span>
        </button>
        <button
          type="button"
          class="segmented-btn"
          :class="{ 'is-active': viewMode === 'team' }"
          @click="viewMode = 'team'"
        >
          <v-icon icon="mdi-account-outline" size="14" />
          <span>{{ t('reports.dimensions.user') }}</span>
        </button>
      </div>
    </div>

    <!-- График -->
    <div class="chart-container flex-grow-1">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}
.text-h {
  color: var(--text-h);
}
.chart-container {
  min-height: 280px;
  width: 100%;
}

/* Стили современного легковесного переключателя */
.segmented-control {
  display: inline-flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 3px;
  gap: 2px;
}

.segmented-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 6px;
  border: none;
  background: transparent;
  color: var(--text);
  font-size: 0.8rem;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.15s ease;
  user-select: none;
}

.segmented-btn:hover {
  color: var(--text-h);
  background: rgba(255, 255, 255, 0.03);
}

.segmented-btn.is-active {
  background: var(--accent);
  color: #ffffff !important;
  font-weight: 600;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.25);
}
</style>