<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useProjectColors } from '../composables/useProjectColors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { TimelinePointDto } from '../types'

const props = defineProps<{
  timeline: TimelinePointDto[]
}>()

const { t } = useI18n()
const { getProjectColor } = useProjectColors()

const chartOption = computed(() => {
  // 1. Собираем уникальные проекты за этот период
  const projectsMap = new Map<number | 'null', string>()
  props.timeline.forEach(day => {
    day.projectBreakdown.forEach(pb => {
      const key = pb.projectId || 'null'
      if (!projectsMap.has(key)) {
        projectsMap.set(key, pb.projectName || t('reports.summary.noProject'))
      }
    })
  })

  // 2. Формируем серии данных для ECharts
  const series = Array.from(projectsMap.entries()).map(([pIdStr, pName]) => {
    const isNull = pIdStr === 'null'
    const numId = isNull ? null : Number(pIdStr)
    
    return {
      name: pName,
      type: 'bar',
      stack: 'Total',
      barMaxWidth: 32,
      itemStyle: { 
        color: getProjectColor(numId),
        borderRadius: [0, 0, 0, 0] 
      },
      // Переводим секунды в часы для оси Y
      data: props.timeline.map(day => {
        const pb = day.projectBreakdown.find(p => p.projectId === numId)
        return pb ? pb.seconds / 3600 : 0
      })
    }
  })

  // Скругляем верхние углы у самого верхнего сегмента каждого столбика
  if (series.length > 0) {
    series[series.length - 1].itemStyle.borderRadius = [4, 4, 0, 0]
  }

  // 3. Формируем массив дат для оси X (формат "15 авг")
  const xAxisData = props.timeline.map(d => dayjs(d.date).format('D MMM'))

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (params: any[]) => {
        let res = `<div style="font-weight:bold;margin-bottom:8px;">${dayjs(props.timeline[params[0].dataIndex].date).format('D MMMM YYYY')}</div>`
        let totalSec = 0
        
        // Сортируем тултип от больших значений к меньшим
        const sorted = [...params].sort((a, b) => b.value - a.value)
        
        sorted.forEach(p => {
          if (p.value > 0) {
            const sec = Math.round(p.value * 3600)
            totalSec += sec
            res += `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                      ${p.marker} <span style="flex:1;">${p.seriesName}</span> <b>${formatSummaryDuration(sec)}</b>
                    </div>`
          }
        })
        res += `<hr style="margin:8px 0; border:0; border-top:1px solid rgba(255,255,255,0.1);" />`
        res += `<div style="display:flex;justify-content:space-between;"><span>${t('dashboard.charts.total')}</span> <b>${formatSummaryDuration(totalSec)}</b></div>`
        return res
      }
    },
    grid: { left: '2%', right: '2%', bottom: '5%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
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
      <v-icon icon="mdi-chart-bar" color="primary" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">{{ t('dashboard.charts.timelineTitle') }}</h3>
    </div>
    <div class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}
.chart-container {
  height: 320px;
  width: 100%;
}
</style>