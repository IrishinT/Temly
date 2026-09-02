<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { HourlyPulsePointDto } from '../types'

const props = defineProps<{
  pulse: HourlyPulsePointDto[]
}>()

const { t } = useI18n()

// Массив из 24 часов ['00:00', '01:00', ... '23:00']
const HOURS = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)

const chartOption = computed(() => {
  const currentHour = new Date().getHours()

  // Формируем данные с подсветкой текущего часа
  const seriesData = props.pulse.map((p) => {
    let color = 'rgba(34, 197, 94, 0.35)' // Прошедшие часы (зеленоватые, приглушенные)
    
    if (p.hour === currentHour) {
      color = '#22c55e' // Текущий час (Яркий зеленый)
    } else if (p.hour > currentHour) {
      color = 'rgba(255, 255, 255, 0.04)' // Будущие часы (Серые, пустые)
    }

    return {
      value: p.totalSeconds / 3600, // Для оси Y в часах
      rawSeconds: p.totalSeconds,
      activeUsers: p.activeUsersCount,
      itemStyle: {
        color,
        borderRadius: [4, 4, 0, 0]
      }
    }
  })

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
      formatter: (params: any[]) => {
        const p = params[0]
        const h = p.dataIndex
        const nextH = (h + 1) % 24
        
        let title = `${String(h).padStart(2, '0')}:00 – ${String(nextH).padStart(2, '0')}:00`
        if (h === currentHour) {
          title += ` <span style="color:#22c55e; margin-left:8px;">${t('live.currentHourBadge', { hour: h })}</span>`
        }

        return `<div style="font-weight:bold;margin-bottom:8px;">${title}</div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;">
                  <span style="opacity:0.7;">${t('live.pulseTooltip.tracked')}</span> 
                  <b>${formatSummaryDuration(p.data.rawSeconds)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span style="opacity:0.7;">${t('live.pulseTooltip.activeUsers')}</span> 
                  <b>${p.data.activeUsers}</b>
                </div>`
      }
    },
    grid: { left: '1%', right: '1%', bottom: '5%', top: '15%', containLabel: true },
    xAxis: {
      type: 'category',
      data: HOURS,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { 
        color: (val: string, index: number) => index === currentHour ? '#22c55e' : 'rgba(255,255,255,0.4)',
        fontWeight: (val: string, index: number) => index === currentHour ? 'bold' : 'normal',
        interval: 2 
      }
    },
    yAxis: {
      type: 'value',
      splitNumber: 3,
      splitLine: { lineStyle: { color: 'rgba(255,255,255,0.05)', type: 'dashed' } },
      axisLabel: { color: 'rgba(255,255,255,0.4)' }
    },
    series: [
      {
        type: 'bar',
        barMaxWidth: 16,
        data: seriesData
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-chart-bar" color="#22c55e" size="22" />
      <h3 class="text-subtitle-1 font-weight-bold mb-0 text-h">{{ t('live.pulseTitle') }}</h3>
    </div>
    
    <div v-if="pulse.length === 0" class="empty-placeholder d-flex align-center justify-center">
      <span class="text-medium-emphasis">{{ t('live.emptyPulse') }}</span>
    </div>
    <div v-else class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.chart-container, .empty-placeholder { height: 260px; width: 100%; }
</style>