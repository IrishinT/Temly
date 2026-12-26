<script setup lang="ts">
import type { TooltipComponentFormatterCallbackParams } from 'echarts'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { UI_KIT_CHART_ACCENTS, UI_KIT_CHART_GRID, UI_KIT_CHART_NO_OUTLINE_STYLE, UI_KIT_CHART_OUTLINE_STYLE, UI_KIT_CHART_TEXT } from '@/modules/ui-kit/uiKitChartTokens'
import type { AveragePulseDto } from '../../types'

const props = withDefaults(defineProps<{
  pulse: AveragePulseDto[]
  uiKitDemo?: boolean
}>(), { uiKitDemo: false })

const { t } = useI18n()
const HOURS = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)

const chartOption = computed(() => {
  const seriesData = HOURS.map((_, h) => {
    const p = props.pulse.find(item => item.hour === h)
    const rawSeconds = p ? p.averageSeconds : 0
    return {
      value: Math.round(rawSeconds / 60),
      rawSeconds,
      itemStyle: { ...(props.uiKitDemo ? (rawSeconds === 0 ? UI_KIT_CHART_NO_OUTLINE_STYLE : UI_KIT_CHART_OUTLINE_STYLE) : {}), color: props.uiKitDemo ? UI_KIT_CHART_ACCENTS.pulse : 'rgba(170, 59, 255, 0.7)', borderRadius: [4, 4, 0, 0] }
    }
  })

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
      formatter: (params: TooltipComponentFormatterCallbackParams) => {
        const list = Array.isArray(params) ? params : [params]
        const p = list[0]
        const data = p.data as { rawSeconds?: number }
        const h = p.dataIndex
        const nextH = (h + 1) % 24
        const timeSlot = `${String(h).padStart(2, '0')}:00 – ${String(nextH).padStart(2, '0')}:00`

        return `<div style="font-weight:bold;margin-bottom:6px;">${timeSlot}</div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span style="opacity:0.7;">${t('dashboard.charts.avgTooltip')}</span> 
                  <b>${formatSummaryDuration(data.rawSeconds)}</b>
                </div>`
      }
    },
    grid: { left: '3%', right: '3%', bottom: '5%', top: '15%', containLabel: true },
    xAxis: {
      type: 'category',
      data: HOURS,
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
      axisLabel: { ...(props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.5)' }), interval: 2 }
    },
    yAxis: {
      type: 'value',
      name: t('dashboard.charts.minutes'),
      nameTextStyle: {
        ...(props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.5)' }),
        align: 'left',
        padding: [0, 0, 8, 0]
      },
      splitLine: { lineStyle: { color: props.uiKitDemo ? UI_KIT_CHART_GRID : 'rgba(255,255,255,0.05)', type: 'dashed' } },
      axisLabel: props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.5)' }
    },
    series: [
      {
        name: t('dashboard.charts.pulseSeries'),
        type: 'bar',
        barMaxWidth: 20,
        data: seriesData
      }
    ]
  }
})
</script>

<template>
  <v-card :class="['chart-card bg-surface border rounded-xl pa-4', uiKitDemo && 'ui-kit-chart-card']" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-chart-bell-curve" :color="uiKitDemo ? UI_KIT_CHART_ACCENTS.pulse : '#aa3bff'" :size="uiKitDemo ? 22 : 24" />
      <h3 :class="['mb-0', uiKitDemo ? 'ui-type-card-title' : 'text-h6 font-weight-bold']">{{ t('dashboard.charts.pulseTitle') }}</h3>
    </div>
    <div class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.chart-container { height: 320px; width: 100%; }
</style>
