<script setup lang="ts">
import '@/modules/analytics/components/charts/Chart.css'
import type { TooltipComponentFormatterCallbackParams } from 'echarts'
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { CHART_TOOLTIP, CHART_ACCENTS, CHART_GRID, CHART_NO_OUTLINE_STYLE, chartTooltipPosition, CHART_TEXT } from '@/common/ui/chartTokens'
import { useLiveTicker } from '../composables/useLiveTicker'
import type { HourlyPulsePointDto, LiveMemberDto } from '../types'

const props = defineProps<{
  pulse: HourlyPulsePointDto[]
  members: LiveMemberDto[]
}>()

const { t } = useI18n()
const ticker = useLiveTicker()

const HOURS = Array.from({ length: 24 }, (_, i) => `${String(i).padStart(2, '0')}:00`)
const chartHost = ref<HTMLElement | null>(null)

const chartOption = computed(() => {
  const currentHour = new Date().getHours()
  const activeColor = CHART_ACCENTS.running

  // Раскидываем тикающие секунды активных таймеров по часам суток
  const liveAdditions = Array(24).fill(0)
  props.members.forEach(m => {
    if (m.isActive && m.currentTimer) {
      const startMs = new Date(m.currentTimer.startTime).getTime()
      const endMs = ticker.currentTimestamp.value

      const startOfToday = new Date().setHours(0, 0, 0, 0)
      let currentChunkMs = Math.max(startMs, startOfToday)

      while (currentChunkMs < endMs) {
        const dateObj = new Date(currentChunkMs)
        const h = dateObj.getHours()
        const nextHourMs = new Date(dateObj).setHours(h + 1, 0, 0, 0)
        const chunkEndMs = Math.min(nextHourMs, endMs)

        liveAdditions[h] += (chunkEndMs - currentChunkMs) / 1000
        currentChunkMs = chunkEndMs
      }
    }
  })

  // Жестко привязываем данные ко всем 24 часам
  const seriesData = HOURS.map((_, h) => {
    const p = props.pulse.find(item => item.hour === h)

    let rawSeconds = (p ? p.totalSeconds : 0) + liveAdditions[h]
    let activeUsers = p ? p.activeUsersCount : 0

    let color = CHART_ACCENTS.pulse

    if (h === currentHour) {
      color = activeColor
      const activeNow = props.members.filter(m => m.isActive).length
      if (activeNow > activeUsers) activeUsers = activeNow
    } else if (h > currentHour) {
      color = CHART_GRID
    }

    return {
      value: rawSeconds / 3600,
      rawSeconds,
      activeUsers,
      itemStyle: {
        ...CHART_NO_OUTLINE_STYLE,
        color,
        borderRadius: [4, 4, 0, 0]
      }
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
        const data = p.data as { rawSeconds?: number, activeUsers?: number }
        const h = p.dataIndex
        const nextH = (h + 1) % 24

        let title = `${String(h).padStart(2, '0')}:00 – ${String(nextH).padStart(2, '0')}:00`
        if (h === currentHour) {
          title += ` <span style="color:${activeColor}; margin-left:8px;">${t('live.currentHour', { hour: h })}</span>`
        }

        return `<div style="font-weight:bold;margin-bottom:8px;">${title}</div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;">
                  <span style="opacity:0.7;">${t('live.pulseTooltip.tracked')}</span>
                  <b>${formatSummaryDuration(data.rawSeconds)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span style="opacity:0.7;">${t('live.pulseTooltip.activeUsers')}</span>
                  <b>${data.activeUsers}</b>
                </div>`
      }
    },
    grid: { left: '1%', right: '1%', bottom: '12%', top: '15%', containLabel: true },
    xAxis: {
      type: 'category',
      data: HOURS,
      axisLine: { show: false },
      axisTick: {
        show: true,
        alignWithLabel: true,
        lineStyle: { color: 'rgba(255, 255, 255, 0.1)' }
      },
      axisLabel: {
        color: (_val: string, index: number) => index === currentHour ? activeColor : CHART_TEXT.color,
        fontWeight: (_val: string, index: number) => index === currentHour ? 700 : CHART_TEXT.fontWeight,
        fontSize: CHART_TEXT.fontSize,
        fontFamily: CHART_TEXT.fontFamily,
        interval: 1
      }
    },
    yAxis: {
      type: 'value',
      splitNumber: 3,
      splitLine: { lineStyle: { color: CHART_GRID, type: 'dashed' } },
      axisLabel: CHART_TEXT
    },
    series: [
      {
        type: 'bar',
        barMaxWidth: 22,
        data: seriesData,
        animationDurationUpdate: 0
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-chart-bar" :color="CHART_ACCENTS.pulse" size="22" />
      <h3 class="ma-0 ui-type-card-title">{{ t('live.pulseTitle') }}</h3>
    </div>

    <div ref="chartHost" class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>
