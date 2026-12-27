<script setup lang="ts">
import DonutChart from '@/modules/analytics/components/charts/DonutChart.vue'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { hexToRgba } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import { buildDisplayNames } from '@/common/utils/displayNames'
import { ENTITY_PALETTE } from '@/common/ui/entityPalette'
import { CHART_TOOLTIP, CHART_ACCENTS, CHART_OUTLINE_STYLE, CHART_SEGMENT_PAD_ANGLE } from '@/common/ui/chartTokens'
import type { ClientShareDto, UserShareDto } from '../../types'
import type { EChartsOption, TooltipComponentFormatterCallbackParams } from 'echarts'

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
  }>(),
  {
    title: '',
    clientShares: () => [],
    userShares: () => [],
    mode: 'clients'
  }
)

const { t } = useI18n()
const getEntityColor = useEntityColor()
const userColors = Object.values(ENTITY_PALETTE)

function userColorAt(index: number) {
  return userColors[index % userColors.length]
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

const chartOption = computed<EChartsOption>(() => {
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
        ...CHART_TOOLTIP,
        formatter: (params: TooltipComponentFormatterCallbackParams) => {
          const p = Array.isArray(params) ? params[0] : params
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
          itemStyle: { ...CHART_OUTLINE_STYLE },
          padAngle: CHART_SEGMENT_PAD_ANGLE,
          label: { show: false },
          data: innerClientData
        },
        {
          name: t('reports.charts.projects'),
          type: 'pie',
          radius: ['50%', '82%'],
          center: ['50%', '50%'],
          itemStyle: { ...CHART_OUTLINE_STYLE, borderRadius: 4 },
          padAngle: CHART_SEGMENT_PAD_ANGLE,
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
      ...CHART_TOOLTIP,
      formatter: (params: TooltipComponentFormatterCallbackParams) => {
        const p = Array.isArray(params) ? params[0] : params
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
        itemStyle: { ...CHART_OUTLINE_STYLE, borderRadius: 4 },
        padAngle: CHART_SEGMENT_PAD_ANGLE,
        label: { show: false },
        data
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card border rounded-xl pa-4 d-flex flex-column h-100" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon
        :icon="mode === 'clients' ? 'mdi-briefcase-outline' : 'mdi-account-group'"
        :color="mode === 'clients' ? CHART_ACCENTS.clients : CHART_ACCENTS.total"
        size="22"
      />
      <span class="ui-type-card-title">
        {{ title || (mode === 'clients' ? t('reports.charts.projectsShare') : t('reports.charts.teamWorkload')) }}
      </span>
    </div>

    <DonutChart
      :option="chartOption"
      :items="legendList"
      :series-name="mode === 'clients' ? t('reports.charts.projects') : t('reports.charts.team')"
    />
  </v-card>
</template>
