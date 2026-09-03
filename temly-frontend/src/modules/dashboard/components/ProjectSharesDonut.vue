<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useProjectColors } from '../composables/useProjectColors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { ProjectShareDto } from '../types'

const props = defineProps<{
  shares: ProjectShareDto[]
}>()

const { t } = useI18n()
const { getProjectColor } = useProjectColors()

const chartOption = computed(() => {
  const data = props.shares.map(s => ({
    value: s.totalSeconds,
    name: s.projectName || t('reports.summary.noProject'),
    itemStyle: { color: getProjectColor(s.projectId) },
    percentage: s.percentage
  }))

  return {
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: any) => {
        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                  ${p.marker} <span style="font-weight:bold;">${p.name}</span>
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
        name: 'Распределение времени',
        type: 'pie',
        radius: ['50%', '75%'],
        center: ['50%', '42%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 6,
          borderColor: '#20222c',
          borderWidth: 3
        },
        label: {
          show: false
        },
        emphasis: {
          scale: true,
          scaleSize: 6
        },
        data
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-chart-donut" color="#06b6d4" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">{{ t('dashboard.charts.sharesTitle') }}</h3>
    </div>
    <div class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.chart-container { height: 320px; width: 100%; }
</style>