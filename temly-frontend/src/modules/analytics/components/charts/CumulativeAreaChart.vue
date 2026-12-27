<script setup lang="ts">
import '@/modules/analytics/components/charts/Chart.css'
import type { TooltipComponentFormatterCallbackParams } from 'echarts'
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { hexToRgba } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { CHART_TOOLTIP, CHART_ACCENTS, CHART_BLUE, CHART_GRID, CHART_TEXT, chartTooltipPosition } from '@/common/ui/chartTokens'
import type { TimelinePointDto } from '../../types'

const props = defineProps<{
  timeline: TimelinePointDto[]
}>()

const { t } = useI18n()
const getEntityColor = useEntityColor()
const chartHost = ref<HTMLElement | null>(null)

const chartOption = computed(() => {
  const xAxisData = props.timeline.map(d => dayjs(d.date).format('D MMM'))

  // 1. Проверяем дубликаты названий проектов
  const seenKeys = new Set<string>()
  const nameOccurrences = new Map<string, number>()

  props.timeline.forEach(day => {
    day.projectBreakdown.forEach(pb => {
      const key = `${pb.clientId}_${pb.projectId}`
      if (!seenKeys.has(key)) {
        seenKeys.add(key)
        const rawName = pb.projectName || t('reports.summary.noProject')
        nameOccurrences.set(rawName, (nameOccurrences.get(rawName) || 0) + 1)
      }
    })
  })

  // 2. Формируем список проектов
  const projectsMap = new Map<string, {
    seriesName: string
    projectName: string
    clientName: string | null
    color: string
    numId: number | null
  }>()

  props.timeline.forEach(day => {
    day.projectBreakdown.forEach(pb => {
      const key = `${pb.clientId}_${pb.projectId}`
      if (!projectsMap.has(key)) {
        const rawName = pb.projectName || t('reports.summary.noProject')
        const isDuplicate = (nameOccurrences.get(rawName) || 0) > 1
        const seriesName = isDuplicate && pb.clientName ? `${rawName} (${pb.clientName})` : rawName

        projectsMap.set(key, {
          seriesName,
          projectName: rawName,
          clientName: pb.clientName || null,
          color: getEntityColor(pb.clientColor),
          numId: pb.projectId
        })
      }
    })
  })

  // 3. Линии с мягкой полупрозрачной подложкой
  const series = Array.from(projectsMap.entries()).map(([key, meta]) => {
    let runningTotal = 0

    const data = props.timeline.map(day => {
      const pb = day.projectBreakdown.find(p => `${p.clientId}_${p.projectId}` === key)
      runningTotal += (pb ? pb.seconds : 0)
      return runningTotal / 3600
    })

    return {
      name: meta.seriesName,
      type: 'line',
      smooth: true,
      showSymbol: false,
      symbolSize: 8,
      itemStyle: { color: meta.color },
      lineStyle: { width: 2.5 },
      // Мягкая область с прозрачностью в цвет проекта
      areaStyle: {
        color: hexToRgba(meta.color, 0.12)
      },
      data
    }
  })

  const metaBySeriesName = new Map<string, { projectName: string; clientName: string | null }>()
  projectsMap.forEach(meta => {
    metaBySeriesName.set(meta.seriesName, {
      projectName: meta.projectName,
      clientName: meta.clientName
    })
  })

  return {
    tooltip: {
      trigger: 'axis',
      ...CHART_TOOLTIP,
      position: chartTooltipPosition(() => chartHost.value),
      formatter: (params: TooltipComponentFormatterCallbackParams) => {
        const list = Array.isArray(params) ? params : [params]
        let res = `<div style="font-weight:bold;margin-bottom:8px;">${dayjs(props.timeline[list[0].dataIndex].date).format('D MMMM YYYY')}</div>`
        const sorted = [...list].sort((a, b) => (b.value as number) - (a.value as number))

        sorted.forEach(p => {
          if ((p.value as number) > 0) {
            const sec = Math.round((p.value as number) * 3600)
            const meta = metaBySeriesName.get(p.seriesName ?? '')
            const projName = meta ? meta.projectName : p.seriesName
            const clientSubtitle = meta?.clientName ? `<div style="font-size:11px;opacity:0.6;line-height:1.2;">${meta.clientName}</div>` : ''

            res += `<div style="display:flex;align-items:flex-start;justify-content:space-between;gap:16px;margin-bottom:6px;">
                      <div style="display:flex;align-items:flex-start;gap:6px;min-width:0;">
                        <span style="margin-top:3px;">${p.marker}</span>
                        <div>
                          <div style="font-weight:600;line-height:1.2;">${projName}</div>
                          ${clientSubtitle}
                        </div>
                      </div>
                      <b style="white-space:nowrap;margin-left:auto;">${formatSummaryDuration(sec)}</b>
                    </div>`
          }
        })
        return res
      }
    },
    legend: {
      show: true,
      type: 'scroll',
      orient: 'horizontal',
      bottom: 0,
      left: 'center',
      icon: 'circle', // Чистый сплошной круг (без белой точки по центру)
      itemWidth: 8,
      itemHeight: 8,
      inactiveColor: CHART_GRID, // Затухание через opacity
      textStyle: CHART_TEXT,
      pageTextStyle: CHART_TEXT,
      pageIconColor: CHART_BLUE[0],
      pageIconInactiveColor: CHART_GRID
    },
    grid: { left: '2%', right: '4%', bottom: '14%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: xAxisData,
      axisLine: { lineStyle: { color: CHART_GRID } },
      axisLabel: CHART_TEXT
    },
    yAxis: {
      type: 'value',
      name: t('dashboard.charts.hours'),
      nameTextStyle: { ...CHART_TEXT, padding: [0, 20, 0, 0] },
      splitLine: { lineStyle: { color: CHART_GRID, type: 'dashed' } },
      axisLabel: CHART_TEXT
    },
    series
  }
})
</script>

<template>
  <v-card class="chart-card border rounded-xl pa-4" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-trending-up" :color="CHART_ACCENTS.growth" size="22" />
      <h3 class="ma-0 ui-type-card-title">{{ t('dashboard.charts.cumulativeTitle') }}</h3>
    </div>
    <div ref="chartHost" class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>
