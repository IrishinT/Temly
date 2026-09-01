<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { TeamWorkloadDto } from '../types'

const props = defineProps<{
  workload: TeamWorkloadDto[]
}>()

const { t } = useI18n()

// Палитра для участников команды
const USER_COLORS = [
  '#06b6d4', // Cyan
  '#aa3bff', // Purple
  '#3b82f6', // Blue
  '#10b981', // Emerald
  '#f59e0b', // Amber
  '#ec4899', // Pink
  '#8b5cf6', // Violet
  '#f97316'  // Orange
]

const chartOption = computed(() => {
  // Сортируем от лидера к меньшему (лидер слева)
  const sorted = [...props.workload].sort((a, b) => b.totalSeconds - a.totalSeconds)
  
  const xAxisData = sorted.map(u => u.userEmail.split('@')[0])
  const seriesData = sorted.map((u, index) => ({
    value: u.totalSeconds / 3600,
    rawSeconds: u.totalSeconds,
    percentage: u.percentage,
    userEmail: u.userEmail,
    itemStyle: {
      color: USER_COLORS[index % USER_COLORS.length],
      borderRadius: [6, 6, 0, 0] // Скругление сверху
    }
  }))

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (params: any[]) => {
        const p = params[0]
        return `<div style="font-weight:bold;margin-bottom:6px;">${p.data.userEmail}</div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:2px;">
                  <span>${t('dashboard.charts.tracked')}</span> <b>${formatSummaryDuration(p.data.rawSeconds)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span>${t('dashboard.charts.teamShare')}</span> <b>${p.data.percentage}%</b>
                </div>`
      }
    },
    // Просторные отступы, чтобы подписи "Часы" и имена не срезались
    grid: { left: '2%', right: '3%', bottom: '8%', top: '14%', containLabel: true },
    xAxis: {
      type: 'category',
      data: xAxisData,
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
      axisLabel: {
        color: '#fff',
        fontWeight: 'bold',
        interval: 0
      }
    },
    yAxis: {
      type: 'value',
      name: t('dashboard.charts.hours'),
      nameTextStyle: { color: 'rgba(255,255,255,0.5)', padding: [0, 20, 0, 0] },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.05)', type: 'dashed' } },
      axisLabel: { color: 'rgba(255,255,255,0.5)' }
    },
    series: [
      {
        name: 'Часы',
        type: 'bar',
        barMaxWidth: 36,
        data: seriesData
      }
    ]
  }
})
</script>

<template>
  <v-card v-if="workload && workload.length > 0" class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-account-group" color="#06b6d4" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">{{ t('dashboard.charts.workloadTitle') }}</h3>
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