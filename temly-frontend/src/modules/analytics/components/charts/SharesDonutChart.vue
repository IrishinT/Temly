<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { hexToRgba } from '@/common/utils/colors'
import { useEntityColor, useEntityPalette } from '@/common/composables/useEntityColor'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { buildDisplayNames } from '@/common/utils/displayNames'
import { UI_KIT_CHART_ACCENTS, UI_KIT_CHART_OUTLINE_STYLE, UI_KIT_CHART_SEGMENT_PAD_ANGLE } from '@/modules/ui-kit/uiKitChartTokens'
import type { ClientShareDto, UserShareDto } from '../../types'
import type VChart from 'vue-echarts'
import type { DefaultLabelFormatterCallbackParams } from 'echarts'

// Запись сегмента донат-диаграммы: внутренний уровень — клиенты, внешний — проекты
interface DonutPoint {
  name: string
  value: number
  percentage: number
  itemStyle: { color: string }
  clientName?: string
  fullName?: string
}

const props = withDefaults(
  defineProps<{
    title?: string
    clientShares?: ClientShareDto[]
    userShares?: UserShareDto[]
    mode?: 'clients' | 'team'
    uiKitDemo?: boolean
  }>(),
  {
    title: '',
    clientShares: () => [],
    userShares: () => [],
    mode: 'clients',
    uiKitDemo: false
  }
)

const { t } = useI18n()
const getEntityColor = useEntityColor()
const chartRef = ref<InstanceType<typeof VChart> | null>(null)
const entityPalette = useEntityPalette()
const uiKitEntityColors = entityPalette ? Object.values(entityPalette) : null
const USER_COLORS = ['#06b6d4', '#aa3bff', '#3b82f6', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#f97316']

function userColorAt(index: number) {
  if (uiKitEntityColors?.length) return uiKitEntityColors[index % uiKitEntityColors.length] ?? USER_COLORS[index % USER_COLORS.length]
  return USER_COLORS[index % USER_COLORS.length]
}

const totalSecondsSum = computed(() => {
  if (props.mode === 'clients') {
    return props.clientShares.reduce((acc, c) => acc + c.totalSeconds, 0)
  }
  return props.userShares.reduce((acc, u) => acc + u.totalSeconds, 0)
})

// Подписи сотрудников (с почтой, если имена совпадают). Ключ в диаграмме — userId
const userDisplayNames = computed(() =>
  buildDisplayNames(
    props.userShares.map((u) => ({ userId: u.userId, userName: u.userName, email: u.userEmail }))
  )
)

const legendList = computed(() => {
  const total = totalSecondsSum.value

  if (props.mode === 'clients') {
    const list: Array<{
      key: string
      title: string
      subtitle: string
      color: string
      totalSeconds: number
      percentage: number
      chartName: string
    }> = []

    props.clientShares.forEach((client) => {
      const baseColor = getEntityColor(client.color)
      client.projects.forEach((proj, idx) => {
        const opacity = Math.max(0.4, 1 - idx * 0.15)
        const projName = proj.projectName || t('reports.summary.noProject')
        const sharePct = total > 0 ? Math.round((proj.totalSeconds / total) * 100) : 0

        list.push({
          key: `${client.clientId || 'no-client'}-${proj.projectId || 'no-proj'}-${idx}`,
          title: projName,
          subtitle: client.clientName || t('reports.summary.noClient'),
          color: hexToRgba(baseColor, opacity),
          totalSeconds: proj.totalSeconds,
          percentage: sharePct,
          chartName: projName
        })
      })
    })

    return list.sort((a, b) => b.totalSeconds - a.totalSeconds)
  }

  return props.userShares.map((u, index) => {
    const sharePct = total > 0 ? Math.round((u.totalSeconds / total) * 100) : 0
    const label = userDisplayNames.value.get(u.userId) ?? u.userName

    return {
      key: String(u.userId),
      title: label,
      subtitle: '',
      color: userColorAt(index),
      totalSeconds: u.totalSeconds,
      percentage: sharePct,
      chartName: String(u.userId)
    }
  }).sort((a, b) => b.totalSeconds - a.totalSeconds)
})

function highlightSector(name: string) {
  if (!chartRef.value) return
  chartRef.value.dispatchAction({
    type: 'highlight',
    seriesName: props.mode === 'clients' ? t('reports.charts.projects') : t('reports.charts.team'),
    name
  })
}

function downplaySector(name: string) {
  if (!chartRef.value) return
  chartRef.value.dispatchAction({
    type: 'downplay',
    seriesName: props.mode === 'clients' ? t('reports.charts.projects') : t('reports.charts.team'),
    name
  })
}

const chartOption = computed(() => {
  const total = totalSecondsSum.value

  if (props.mode === 'clients') {
    const innerClientData: DonutPoint[] = []
    const outerProjectData: DonutPoint[] = []

    props.clientShares.forEach((client) => {
      const baseColor = getEntityColor(client.color)
      const clientPct = total > 0 ? Math.round((client.totalSeconds / total) * 100) : 0

      innerClientData.push({
        value: client.totalSeconds,
        name: client.clientName || t('reports.summary.noClient'),
        percentage: clientPct,
        itemStyle: { color: baseColor }
      })

      client.projects.forEach((project, index) => {
        const opacity = Math.max(0.4, 1 - index * 0.15)
        const projPct = total > 0 ? Math.round((project.totalSeconds / total) * 100) : 0

        outerProjectData.push({
          value: project.totalSeconds,
          name: project.projectName || t('reports.summary.noProject'),
          clientName: client.clientName || t('reports.summary.noClient'),
          percentage: projPct,
          itemStyle: { color: hexToRgba(baseColor, opacity) }
        })
      })
    })

    return {
      tooltip: {
        trigger: 'item',
        confine: true,
        backgroundColor: 'rgba(32, 34, 44, 0.95)',
        borderColor: 'rgba(255, 255, 255, 0.1)',
        textStyle: { color: '#fff' },
        formatter: (p: DefaultLabelFormatterCallbackParams) => {
          const d = p.data as DonutPoint
          const title = p.seriesIndex === 0 ? d.name : `${d.clientName} / ${d.name}`
          return `<div style="display:flex;align-items:flex-start;gap:8px;margin-bottom:8px;max-width:280px;white-space:normal;line-height:1.4;">
                    <span style="margin-top:4px;">${p.marker}</span><span style="font-weight:bold;word-break:break-word;">${title}</span>
                  </div>
                  <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;"><span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(d.value)}</b></div>
                  <div style="display:flex;justify-content:space-between;gap:16px;"><span>${t('dashboard.charts.share')}</span> <b>${d.percentage}%</b></div>`
        }
      },
      series: [
        {
          name: t('reports.charts.clients'),
          type: 'pie',
          radius: ['0%', '42%'],
          center: ['50%', '50%'],
          itemStyle: props.uiKitDemo ? { ...UI_KIT_CHART_OUTLINE_STYLE } : { borderColor: '#20222c', borderWidth: 2 },
          padAngle: props.uiKitDemo ? UI_KIT_CHART_SEGMENT_PAD_ANGLE : 0,
          label: { show: false },
          data: innerClientData
        },
        {
          name: t('reports.charts.projects'),
          type: 'pie',
          radius: ['50%', '82%'],
          center: ['50%', '50%'],
          itemStyle: props.uiKitDemo ? { ...UI_KIT_CHART_OUTLINE_STYLE, borderRadius: 4 } : { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 },
          padAngle: props.uiKitDemo ? UI_KIT_CHART_SEGMENT_PAD_ANGLE : 0,
          label: { show: false },
          data: outerProjectData
        }
      ]
    }
  }

  const data = props.userShares.map((u, index) => {
    const sharePct = total > 0 ? Math.round((u.totalSeconds / total) * 100) : 0
    return {
      value: u.totalSeconds,
      name: String(u.userId),
      fullName: userDisplayNames.value.get(u.userId) ?? u.userName,
      itemStyle: { color: userColorAt(index) },
      percentage: sharePct
    }
  })

  return {
    tooltip: {
      trigger: 'item',
      confine: true,
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: DefaultLabelFormatterCallbackParams) => {
        const d = p.data as DonutPoint
        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">${p.marker} <span style="font-weight:bold;">${d.fullName}</span></div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;"><span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(d.value)}</b></div>
                <div style="display:flex;justify-content:space-between;gap:16px;"><span>${t('dashboard.charts.share')}</span> <b>${d.percentage}%</b></div>`
      }
    },
    series: [
      {
        name: t('reports.charts.team'),
        type: 'pie',
        radius: ['50%', '82%'],
        center: ['50%', '50%'],
        itemStyle: props.uiKitDemo ? { ...UI_KIT_CHART_OUTLINE_STYLE, borderRadius: 4 } : { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 },
        padAngle: props.uiKitDemo ? UI_KIT_CHART_SEGMENT_PAD_ANGLE : 0,
        label: { show: false },
        data
      }
    ]
  }
})
</script>

<template>
  <v-card :class="['chart-card bg-surface border rounded-xl pa-4 d-flex flex-column h-100', props.uiKitDemo && 'ui-kit-chart-card']" elevation="0">
    <div :class="['d-flex align-center ga-2', props.uiKitDemo ? 'mb-4' : 'mb-2']">
      <v-icon
        :icon="mode === 'clients' ? 'mdi-briefcase-outline' : 'mdi-account-group'"
        :color="props.uiKitDemo ? (mode === 'clients' ? UI_KIT_CHART_ACCENTS.clients : 'primary') : (mode === 'clients' ? '#06b6d4' : '#aa3bff')"
        size="22"
      />
      <span :class="['font-weight-bold text-h', props.uiKitDemo ? 'ui-type-card-title' : 'text-subtitle-1']">
        {{ title || (mode === 'clients' ? t('reports.charts.projectsShare') : t('reports.charts.teamWorkload')) }}
      </span>
    </div>

    <div class="donut-with-legend d-flex flex-column flex-sm-row align-center flex-grow-1 min-w-0">
      <div class="chart-wrapper flex-shrink-0">
        <v-chart ref="chartRef" :option="chartOption" autoresize />
      </div>

      <div class="legend-list-container flex-grow-1 min-w-0 ml-sm-4 mt-3 mt-sm-0 w-100">
        <div class="legend-scroll-area">
          <div
            v-for="item in legendList"
            :key="item.key"
            class="legend-item d-flex align-center px-3 py-1 rounded-lg cursor-pointer min-w-0"
            :title="item.subtitle ? `${item.subtitle} / ${item.title}` : item.title"
            @mouseenter="highlightSector(item.chartName)"
            @mouseleave="downplaySector(item.chartName)"
          >
            <span class="legend-color-dot flex-shrink-0 mr-2" :style="{ backgroundColor: item.color }"></span>

            <div class="min-w-0 item-text-container flex-shrink-1">
              <span :class="[props.uiKitDemo ? 'ui-type-control' : 'text-caption font-weight-bold', 'text-h d-block line-height-tight', !props.uiKitDemo && 'text-truncate']">
                {{ item.title }}
              </span>
              <span v-if="item.subtitle" class="client-subtext text-truncate d-block">
                {{ item.subtitle }}
              </span>
            </div>

            <div class="leader-line flex-grow-1 mx-2"></div>

            <div class="d-flex align-center ga-2 flex-shrink-0">
              <span class="text-caption font-mono font-weight-medium text-h duration-col">
                {{ formatSummaryDuration(item.totalSeconds) }}
              </span>
              <span :class="['percentage-badge', props.uiKitDemo && 'ui-type-control']">
                {{ item.percentage }}%
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}
.text-h {
  color: var(--ui-kit-text-primary);
}
.min-w-0 {
  min-width: 0;
}
.cursor-pointer {
  cursor: pointer;
}
.font-mono {
  font-family: var(--v-font-body);
}

.chart-card {
  container-type: inline-size;
}

.donut-with-legend {
  height: 100%;
  min-height: 240px;
}
.chart-wrapper {
  width: 190px;
  height: 190px;
}
.legend-list-container {
  max-height: 240px;
  overflow-y: auto;
  padding-right: 6px;
}

.legend-list-container::-webkit-scrollbar {
  width: 4px;
}
.legend-list-container::-webkit-scrollbar-track {
  background: transparent;
}
.legend-list-container::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.15);
  border-radius: 4px;
}
.legend-list-container::-webkit-scrollbar-thumb:hover {
  background: rgba(255, 255, 255, 0.3);
}

.legend-scroll-area {
  display: grid;
  grid-template-columns: 1fr;
  gap: 6px;
}

@container (min-width: 720px) {
  .legend-scroll-area {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px 24px;
  }
}

.legend-item {
  transition: background 0.15s ease;
  min-height: 36px;
}
.legend-item:hover {
  background: rgba(255, 255, 255, 0.05);
}
.legend-color-dot {
  width: 10px;
  height: 10px;
  border-radius: 3px;
}
.line-height-tight {
  line-height: 1.25;
}
.client-subtext {
  font-size: 0.72rem !important;
  color: var(--ui-kit-text-secondary);
  opacity: 0.65;
  line-height: 1.2;
}

.item-text-container {
  min-width: 0;
}

.leader-line {
  height: 1px;
  border-bottom: 1px dashed rgba(255, 255, 255, 0.12);
  min-width: 14px;
  align-self: center;
}
.legend-item:hover .leader-line {
  border-bottom-color: rgba(255, 255, 255, 0.25);
}

.percentage-badge {
  font-family: var(--v-font-body);
  font-size: 0.72rem;
  color: var(--ui-kit-text-secondary);
  background: rgba(255, 255, 255, 0.05);
  border-radius: 4px;
  padding: 1px 5px;
  line-height: 1.2;
}
.legend-item:hover .percentage-badge {
  background: rgba(255, 255, 255, 0.1);
  color: var(--ui-kit-text-primary);
}

.duration-col {
  text-align: right;
  white-space: nowrap;
}

@media (max-width: 600px) {
  .chart-wrapper {
    width: 100%;
    height: 180px;
  }
}
</style>
