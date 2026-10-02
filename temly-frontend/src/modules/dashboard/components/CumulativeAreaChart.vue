<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { getPaletteColorHex } from '@/common/utils/colors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { TimelinePointDto } from '../types'

// Теперь принимаем timeline, чтобы разбить итог по проектам
const props = defineProps<{
  timeline: TimelinePointDto[]
}>()

const { t } = useI18n()

const chartOption = computed(() => {
  const xAxisData = props.timeline.map(d => dayjs(d.date).format('D MMM'))
  
  // 1. Ищем все уникальные проекты
  const projectsMap = new Map<number | 'null', { name: string, color: string }>()
  props.timeline.forEach(day => {
    day.projectBreakdown.forEach(pb => {
      const key = pb.projectId || 'null'
      if (!projectsMap.has(key)) {
        projectsMap.set(key, {
          name: pb.projectName || t('reports.summary.noProject'),
          color: getPaletteColorHex(pb.clientColor)
        })
      }
    })
  })

  // 2. Строим линии с нарастающим итогом (running total)
  const series = Array.from(projectsMap.entries()).map(([pIdStr, meta]) => {
    const numId = pIdStr === 'null' ? null : Number(pIdStr)
    let runningTotal = 0
    
    const data = props.timeline.map(day => {
      const pb = day.projectBreakdown.find(p => p.projectId === numId)
      runningTotal += (pb ? pb.seconds : 0)
      return runningTotal / 3600
    })

    return {
      name: meta.name,
      type: 'line',
      smooth: true,
      showSymbol: false,
      symbolSize: 8,
      itemStyle: { color: meta.color },
      lineStyle: { width: 3 },
      data
    }
  })

  return {
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (params: any[]) => {
        let res = `<div style="font-weight:bold;margin-bottom:8px;">${dayjs(props.timeline[params[0].dataIndex].date).format('D MMMM YYYY')}</div>`
        
        const sorted = [...params].sort((a, b) => b.value - a.value)
        sorted.forEach(p => {
          if (p.value > 0) {
            const sec = Math.round(p.value * 3600)
            res += `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                      ${p.marker} <span style="flex:1;">${p.seriesName}</span> <b>${formatSummaryDuration(sec)}</b>
                    </div>`
          }
        })
        return res
      }
    },
    grid: { left: '2%', right: '4%', bottom: '5%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: xAxisData,
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
      axisLabel: { color: 'rgba(255,255,255,0.5)' }
    },
    yAxis: {
      type: 'value',
      name: t('dashboard.charts.hours'),
      nameTextStyle: { color: 'rgba(255,255,255,0.5)', padding: [0, 20, 0, 0] },
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.05)', type: 'dashed' } },
      axisLabel: { color: 'rgba(255,255,255,0.5)' }
    },
    series
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-trending-up" color="#f59e0b" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">{{ t('dashboard.charts.cumulativeTitle') }}</h3>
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