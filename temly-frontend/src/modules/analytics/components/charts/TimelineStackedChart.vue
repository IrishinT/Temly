<script setup lang="ts">
import type { TooltipComponentFormatterCallbackParams } from 'echarts'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { UI_KIT_CHART_ACCENTS, UI_KIT_CHART_BLUE, UI_KIT_CHART_GRID, UI_KIT_CHART_NO_OUTLINE_STYLE, UI_KIT_CHART_OUTLINE_STYLE, UI_KIT_CHART_TEXT } from '@/modules/ui-kit/uiKitChartTokens'
import type { TimelinePointDto } from '../../types'

const props = withDefaults(defineProps<{
  timeline: TimelinePointDto[]
  uiKitDemo?: boolean
}>(), { uiKitDemo: false })

const { t } = useI18n()
const getEntityColor = useEntityColor()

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
  const series = Array.from(projectsMap.entries()).map(([key, meta]) => {
    return {
      name: meta.seriesName,
      type: 'bar',
      stack: 'Total',
      barMaxWidth: 32,
      itemStyle: { ...(props.uiKitDemo ? UI_KIT_CHART_OUTLINE_STYLE : {}), color: meta.color, borderRadius: [0, 0, 0, 0] },
      data: props.timeline.map(day => {
        const pb = day.projectBreakdown.find(p => `${p.clientId}_${p.projectId}` === key)
        const value = pb ? pb.seconds / 3600 : 0
        return props.uiKitDemo && value === 0 ? { value, itemStyle: UI_KIT_CHART_NO_OUTLINE_STYLE } : value
      })
    }
  })

  if (series.length > 0) {
    series[series.length - 1].itemStyle.borderRadius = [4, 4, 0, 0]
  }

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
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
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
                      <b style="font-family:monospace;white-space:nowrap;margin-left:auto;">${formatSummaryDuration(sec)}</b>
                    </div>`
          }
        })

        res += '<hr style="margin:8px 0; border:0; border-top:1px solid rgba(255,255,255,0.1);" />'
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
      formatter: (name: string) => props.uiKitDemo || name.length <= 24 ? name : name.slice(0, 22) + '…',
      textStyle: props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.7)', fontSize: 12 },
      ...(props.uiKitDemo ? { itemStyle: UI_KIT_CHART_NO_OUTLINE_STYLE } : {}),
      pageTextStyle: { color: '#fff' },
      pageIconColor: props.uiKitDemo ? UI_KIT_CHART_BLUE[0] : '#aa3bff',
      pageIconInactiveColor: 'rgba(255,255,255,0.2)',
      itemWidth: 10,
      itemHeight: 10
    },
    grid: { left: '2%', right: '4%', bottom: '14%', top: '10%', containLabel: true },
    xAxis: {
      type: 'category',
      data: xAxisData,
      axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
      axisLabel: props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.5)' }
    },
    yAxis: {
      type: 'value',
      name: t('dashboard.charts.hours'),
      nameTextStyle: { ...(props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.5)' }), padding: [0, 20, 0, 0] },
      splitLine: { lineStyle: { color: props.uiKitDemo ? UI_KIT_CHART_GRID : 'rgba(255,255,255,0.05)', type: 'dashed' } },
      axisLabel: props.uiKitDemo ? UI_KIT_CHART_TEXT : { color: 'rgba(255,255,255,0.5)' }
    },
    series
  }
})
</script>

<template>
  <v-card :class="['chart-card bg-surface border rounded-xl pa-4', uiKitDemo && 'ui-kit-chart-card']" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-chart-bar" :color="uiKitDemo ? UI_KIT_CHART_ACCENTS.projects : 'primary'" :size="uiKitDemo ? 22 : 24" />
      <h3 :class="['mb-0', uiKitDemo ? 'ui-type-card-title' : 'text-h6 font-weight-bold']">{{ t('dashboard.charts.timelineTitle') }}</h3>
    </div>
    <div class="chart-container">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--ui-kit-surface) !important; }
.chart-container { height: 340px; width: 100%; }
</style>
