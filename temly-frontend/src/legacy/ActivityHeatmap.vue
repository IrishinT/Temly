<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { HeatmapCellDto } from '../types'

const props = defineProps<{
  heatmap: HeatmapCellDto[]
}>()

const { t, locale } = useI18n()

const HOURS = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)

// Гарантированный массив дней недели без сбоев i18n
const DAYS_BY_LOCALE: Record<string, string[]> = {
  ru: ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'],
  en: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
}

const currentDays = computed(() => DAYS_BY_LOCALE[locale.value] || DAYS_BY_LOCALE.en)

const chartOption = computed(() => {
  let maxSeconds = 0
  props.heatmap.forEach(cell => {
    if (cell.seconds > maxSeconds) maxSeconds = cell.seconds
  })

  const effectiveMax = maxSeconds > 0 ? maxSeconds : 3600

  const data = props.heatmap.map(cell => [
    cell.hour,
    cell.dayOfWeek - 1,
    cell.seconds
  ])

  return {
    tooltip: {
      position: 'top',
      confine: true,
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      padding: [8, 12],
      textStyle: { color: '#fff' },
      formatter: (params: any) => {
        const item = Array.isArray(params) ? params[0] : params
        if (!item || !item.data) return ''

        const [hour, dayIndex, sec] = item.data
        const nextHour = (hour + 1) % 24
        const timeSlot = `${String(hour).padStart(2, '0')}:00 – ${String(nextHour).padStart(2, '0')}:00`
        
        return `<div style="font-weight:bold;margin-bottom:4px;">${currentDays.value[dayIndex]}, ${timeSlot}</div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span style="opacity:0.7;">${t('dashboard.charts.total')}</span> 
                  <b>${formatSummaryDuration(sec)}</b>
                </div>`
      }
    },
    grid: { left: '2%', right: '3%', bottom: '5%', top: '4%', containLabel: true },
    xAxis: {
      type: 'category',
      data: HOURS,
      splitArea: { show: false },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
      axisLabel: { color: 'rgba(255,255,255,0.4)', interval: 2 }
    },
    yAxis: {
      type: 'category',
      data: currentDays.value,
      inverse: true,
      splitArea: { show: false },
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.08)' } },
      axisLabel: { color: 'rgba(255,255,255,0.8)', fontWeight: 'bold' }
    },
    visualMap: {
      show: false,
      type: 'piecewise',
      pieces: [
        { min: 0, max: 0, color: '#282a36' },
        { min: 1, max: effectiveMax * 0.25, color: '#4a2574' },
        { min: effectiveMax * 0.25, max: effectiveMax * 0.5, color: '#7432b0' },
        { min: effectiveMax * 0.5, max: effectiveMax * 0.75, color: '#9d3fe8' },
        { min: effectiveMax * 0.75, color: '#bd5fff' }
      ]
    },
    series: [
      {
        name: 'Activity',
        type: 'heatmap',
        data,
        label: { show: false },
        itemStyle: {
          borderRadius: 4,
          borderColor: '#20222c',
          borderWidth: 3
        }
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-calendar-clock" color="#aa3bff" size="24" />
      <h3 class="text-h6 font-weight-bold mb-0">{{ t('dashboard.charts.heatmapTitle') }}</h3>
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