<script setup lang="ts">
import { computed } from 'vue'
import dayjs from 'dayjs'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { WorkSchedulePointDto } from '../types'

const props = defineProps<{
  schedule: WorkSchedulePointDto[]
}>()

const { t } = useI18n()

// Оставляем только дни с существенной активностью (от 2 минут), убирая пустые дни и артефакты
const activeSchedule = computed(() => {
  const active = props.schedule.filter(d => d.totalSeconds > 120 && d.earliestStart && d.latestEnd)
  return active.length > 0 ? active : props.schedule.slice(-7)
})

const chartOption = computed(() => {
  const yAxisData = activeSchedule.value.map(d => dayjs(d.date).format('D MMM'))

  // Смещение старта по горизонтали (в часах)
  const baseOffsets = activeSchedule.value.map(d => {
    if (!d.earliestStart || d.totalSeconds === 0) return 0
    const start = dayjs(d.earliestStart)
    return start.hour() + start.minute() / 60
  })

  // Ширина рабочего интервала (в часах)
  const floatingSpans = activeSchedule.value.map((d, index) => {
    if (!d.latestEnd || d.totalSeconds === 0) return 0
    const end = dayjs(d.latestEnd)
    const endDec = end.hour() + end.minute() / 60
    const startDec = baseOffsets[index]
    
    return {
      value: Math.max(0.3, endDec - startDec),
      rawStart: d.earliestStart,
      rawEnd: d.latestEnd,
      trackedSeconds: d.totalSeconds,
      date: d.date
    }
  })

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (params: any[]) => {
        const item = params.find(p => p.seriesIndex === 1)?.data
        if (!item || item.trackedSeconds === 0) {
          return `<b>${dayjs(activeSchedule.value[params[0].dataIndex].date).format('D MMMM YYYY')}</b><br/>${t('dashboard.charts.noEntries')}`
        }

        const startStr = dayjs(item.rawStart).format('HH:mm')
        const endStr = dayjs(item.rawEnd).format('HH:mm')

        return `<div style="font-weight:bold;margin-bottom:6px;">${dayjs(item.date).format('D MMMM YYYY')}</div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:2px;">
                  <span>${t('dashboard.charts.scheduleBounds')}</span> <b>${startStr} – ${endStr}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span>${t('dashboard.charts.pureTime')}</span> <b>${formatSummaryDuration(item.trackedSeconds)}</b>
                </div>`
      }
    },
    // Просторные отступы со всех сторон, чтобы ничего не обрезалось
    grid: { left: '2%', right: '5%', bottom: '8%', top: '5%', containLabel: true },
    xAxis: {
      type: 'value',
      min: 0,
      max: 24,
      interval: 4,
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.05)', type: 'dashed' } },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
      axisLabel: {
        color: 'rgba(255,255,255,0.5)',
        formatter: (val: number) => `${String(val).padStart(2, '0')}:00`
      }
    },
    yAxis: {
      type: 'category',
      data: yAxisData,
      inverse: true,
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
      axisLabel: { color: '#fff', fontWeight: 'bold' }
    },
    series: [
      {
        name: 'Offset',
        type: 'bar',
        stack: 'Schedule',
        itemStyle: { color: 'transparent' },
        emphasis: { itemStyle: { color: 'transparent' } },
        data: baseOffsets
      },
      {
        name: 'Schedule',
        type: 'bar',
        stack: 'Schedule',
        barMaxWidth: 16,
        itemStyle: {
          color: '#f59e0b',
          borderRadius: 4
        },
        data: floatingSpans
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-timelapse" color="#f59e0b" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">{{ t('dashboard.charts.scheduleTitle') }}</h3>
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