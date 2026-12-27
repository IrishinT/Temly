<script setup lang="ts">
import '@/modules/analytics/components/charts/Chart.css'
import type { TooltipComponentFormatterCallbackParams } from 'echarts'
import { computed, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { CHART_TOOLTIP, CHART_ACCENTS, CHART_BLUE, CHART_GRID, CHART_NO_OUTLINE_STYLE, CHART_SEGMENT_SEPARATOR_STYLE, chartTooltipPosition, CHART_TEXT } from '@/common/ui/chartTokens'
import type { TimelinePointDto } from '../../types'

const props = defineProps<{
  timeline: TimelinePointDto[]
}>()

const { t } = useI18n()
const getEntityColor = useEntityColor()
const chartHost = ref<HTMLElement | null>(null)

const chartOption = computed(() => {
  // 1. Проверяем, есть ли дубликаты названий проектов у разных клиентов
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

  // 2. Собираем уникальные проекты
  const projectsMap = new Map<string, {
    seriesName: string
    projectName: string
    clientName: string | null
    color: string
  }>()

  props.timeline.forEach(day => {
    day.projectBreakdown.forEach(pb => {
      const key = `${pb.clientId}_${pb.projectId}`
      if (!projectsMap.has(key)) {
        const rawName = pb.projectName || t('reports.summary.noProject')
        // Добавляем клиента в имя только если есть дубликат у другого клиента
        const isDuplicate = (nameOccurrences.get(rawName) || 0) > 1
        const seriesName = isDuplicate && pb.clientName ? `${rawName} (${pb.clientName})` : rawName

        projectsMap.set(key, {
          seriesName,
          projectName: rawName,
          clientName: pb.clientName || null,
          color: getEntityColor(pb.clientColor)
        })
      }
    })
  })

  // 3. Формируем серии
  const projectKeys = Array.from(projectsMap.keys())
  const topProjectByDay = props.timeline.map(day => {
    const activeKeys = new Set(day.projectBreakdown.filter(project => project.seconds > 0).map(project => `${project.clientId}_${project.projectId}`))
    return [...projectKeys].reverse().find(key => activeKeys.has(key))
  })

  const series = Array.from(projectsMap.entries()).map(([key, meta]) => {
    return {
      name: meta.seriesName,
      type: 'bar',
      stack: 'Total',
      barMaxWidth: 32,
      itemStyle: { color: meta.color },
      data: props.timeline.map((day, index) => {
        const pb = day.projectBreakdown.find(p => `${p.clientId}_${p.projectId}` === key)
        const value = pb ? pb.seconds / 3600 : 0
        return {
          value,
          itemStyle: {
            ...CHART_SEGMENT_SEPARATOR_STYLE,
            ...(topProjectByDay[index] === key ? { borderRadius: [4, 4, 0, 0] } : {})
          }
        }
      })
    }
  })

  const xAxisData = props.timeline.map(d => dayjs(d.date).format('D MMM'))

  // Карта для быстрого поиска метаданных в тултипе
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
      axisPointer: { type: 'shadow' },
      ...CHART_TOOLTIP,
      position: chartTooltipPosition(() => chartHost.value),
      formatter: (params: TooltipComponentFormatterCallbackParams) => {
        const list = Array.isArray(params) ? params : [params]
        let res = `<div style="font-weight:bold;margin-bottom:8px;">${dayjs(props.timeline[list[0].dataIndex].date).format('D MMMM YYYY')}</div>`
        let totalSec = 0
        const sorted = [...list].sort((a, b) => (b.value as number) - (a.value as number))

        sorted.forEach(p => {
          if ((p.value as number) > 0) {
            const sec = Math.round((p.value as number) * 3600)
            totalSec += sec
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

        res += `<hr style="margin:8px 0; border:0; border-top:1px solid ${CHART_GRID};" />`
        res += `<div style="display:flex;justify-content:space-between;"><span>${t('dashboard.charts.total')}</span> <b>${formatSummaryDuration(totalSec)}</b></div>`
        return res
      }
    },
    legend: {
      show: true,
      type: 'scroll',
      orient: 'horizontal',
      bottom: 0,
      left: 'center',
      textStyle: CHART_TEXT,
      itemStyle: CHART_NO_OUTLINE_STYLE,
      pageTextStyle: CHART_TEXT,
      pageIconColor: CHART_BLUE[0],
      pageIconInactiveColor: CHART_GRID,
      itemWidth: 10,
      itemHeight: 10
    },
    grid: { left: '2%', right: '4%', bottom: '14%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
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
      <v-icon icon="mdi-chart-bar" :color="CHART_ACCENTS.projects" size="22" />
      <h3 class="ma-0 ui-type-card-title">{{ t('dashboard.charts.timelineTitle') }}</h3>
    </div>
    <div ref="chartHost" class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>
