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
                  <span>Время:</span> <b>${formatSummaryDuration(p.data.value)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span>Доля:</span> <b>${p.data.percentage}%</b>
                </div>`
      }
    },
    legend: {
      type: 'scroll',
      orient: 'vertical',
      right: '0%',
      top: 'middle',
      textStyle: { color: 'rgba(255,255,255,0.7)' },
      pageTextStyle: { color: '#fff' },
      pageIconColor: '#aa3bff'
    },
    series: [
      {
        name: 'Распределение времени',
        type: 'pie',
        radius: ['60%', '80%'], // Сделали кольцо тоньше
        center: ['35%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 6, // Красивые скругления
          borderColor: '#20222c', // Точный HEX цвет карточки вместо var()
          borderWidth: 3
        },
        label: { show: false },
        labelLine: { show: false },
        data
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <h3 class="text-h6 font-weight-bold mb-4">Распределение по проектам</h3>
    <div class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.chart-container { height: 320px; width: 100%; }
</style>