<script setup lang="ts">
import '@/modules/analytics/components/charts/Chart.css'
import type { TooltipComponentFormatterCallbackParams } from 'echarts'
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { CHART_TOOLTIP, CHART_ACCENTS, CHART_GRID, CHART_NO_OUTLINE_STYLE, chartTooltipPosition, CHART_TEXT } from '@/common/ui/chartTokens'
import type { AveragePulseDto } from '../../types'

const props = defineProps<{
  pulse: AveragePulseDto[]
}>()

const { t } = useI18n()
const HOURS = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)
const chartHost = ref<HTMLElement | null>(null)

const chartOption = computed(() => {
  const seriesData = HOURS.map((_, h) => {
    const p = props.pulse.find(item => item.hour === h)
    const rawSeconds = p ? p.averageSeconds : 0
    return {
      value: Math.round(rawSeconds / 60),
      rawSeconds,
      itemStyle: { ...CHART_NO_OUTLINE_STYLE, color: CHART_ACCENTS.pulse, borderRadius: [4, 4, 0, 0] }
    }
  })

  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      ...CHART_TOOLTIP,
      position: chartTooltipPosition(() => chartHost.value),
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
      axisLine: { lineStyle: { color: CHART_GRID } },
      axisLabel: { ...CHART_TEXT, interval: 2 }
    },
    yAxis: {
      type: 'value',
      name: t('dashboard.charts.minutes'),
      nameTextStyle: {
        ...CHART_TEXT,
        align: 'left',
        padding: [0, 0, 8, 0]
      },
      splitLine: { lineStyle: { color: CHART_GRID, type: 'dashed' } },
      axisLabel: CHART_TEXT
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
  <v-card class="chart-card border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-chart-bell-curve" :color="CHART_ACCENTS.pulse" size="22" />
      <h3 class="ma-0 ui-type-card-title">{{ t('dashboard.charts.pulseTitle') }}</h3>
    </div>
    <div ref="chartHost" class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>
