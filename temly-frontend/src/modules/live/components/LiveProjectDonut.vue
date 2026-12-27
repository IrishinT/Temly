<script setup lang="ts">
import DonutChart from '@/modules/analytics/components/charts/DonutChart.vue'
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { hexToRgba, NO_ENTITY_COLOR } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { CHART_TOOLTIP, CHART_GRID, CHART_ACCENTS, CHART_OUTLINE_STYLE, CHART_SEGMENT_PAD_ANGLE, CHART_TEXT, CHART_TEXT_PRIMARY } from '@/common/ui/chartTokens'
import { formatSummaryDuration, formatDurationClock } from '@/modules/tracker/utils/history'
import { useLiveTicker } from '../composables/useLiveTicker'
import type { LiveProjectShareDto, LiveMemberDto } from '../types'
import type { ProjectResponse } from '@/modules/projects/types'
import type { EChartsOption, TooltipComponentFormatterCallbackParams } from 'echarts'

interface ProjectPoint {
  name?: string
  clientName?: string
  value?: number
  percentage?: number
}

const props = defineProps<{
  shares: LiveProjectShareDto[]
  summaryTotal: number
  members: LiveMemberDto[]
  projects?: ProjectResponse[]
}>()

const { t } = useI18n()
const ticker = useLiveTicker()
const workspaceStore = useWorkspaceStore()
const getEntityColor = useEntityColor()

// Загружаем проекты воркспейса для получения реальных клиентов и их цветов
const { data: loadedProjects } = useQuery({
  queryKey: ['projects', 'all', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<ProjectResponse[]>('/projects?includeArchived=true')
    return res.data
  },
  enabled: computed(() => props.projects === undefined && !!workspaceStore.activeWorkspaceId)
})
const projects = computed(() => props.projects ?? loadedProjects.value)

interface ClientGroup {
  clientId: number | null
  clientName: string
  color: string
  totalSeconds: number
  projects: Array<{
    projectId: number | null
    projectName: string
    totalSeconds: number
  }>
}

// 1. Агрегация данных с учетом тикающих активных таймеров
const stats = computed(() => {
  let liveTotal = 0
  const liveProjectAdditions = new Map<number | null, number>()

  props.members.forEach((m) => {
    if (m.isActive && m.currentTimer) {
      const sec = ticker.getElapsedSeconds(m.currentTimer.startTime)
      liveTotal += sec
      const pid = m.currentTimer.projectId
      liveProjectAdditions.set(pid, (liveProjectAdditions.get(pid) || 0) + sec)
    }
  })

  const remainingAdditions = new Map(liveProjectAdditions)
  const projectSecondsMap = new Map<number | null, { projectName: string; totalSeconds: number }>()

  // Данные из ответа бэкенда
  props.shares.forEach((s) => {
    const liveSec = remainingAdditions.get(s.projectId) || 0
    const finalSec = s.totalSeconds + liveSec
    remainingAdditions.delete(s.projectId)

    if (finalSec > 0) {
      projectSecondsMap.set(s.projectId, {
        projectName: s.projectName || t('live.noProject'),
        totalSeconds: finalSec
      })
    }
  })

  // Новые проекты, запущенные прямо сейчас
  remainingAdditions.forEach((sec, pid) => {
    if (sec > 0) {
      const m = props.members.find((member) => member.isActive && member.currentTimer?.projectId === pid)
      const pName = m?.currentTimer?.projectName || t('live.noProject')
      projectSecondsMap.set(pid, {
        projectName: pName,
        totalSeconds: sec
      })
    }
  })

  // Группировка по клиентам для правильного распределения палитры
  const clientGroupsMap = new Map<string, ClientGroup>()

  projectSecondsMap.forEach((pData, pid) => {
    const projectEntity = projects.value?.find((p) => p.id === pid)
    const isNoProject = pid === null

    const clientId = isNoProject ? null : (projectEntity?.clientId ?? null)
    const clientName = isNoProject
      ? t('live.noProject')
      : (projectEntity?.clientName || t('reports.summary.noClient'))
    const colorHex = isNoProject
      ? NO_ENTITY_COLOR
      : getEntityColor(projectEntity?.clientColor)

    const groupKey = `${clientId ?? 'none'}-${clientName}`

    if (!clientGroupsMap.has(groupKey)) {
      clientGroupsMap.set(groupKey, {
        clientId,
        clientName,
        color: colorHex,
        totalSeconds: 0,
        projects: []
      })
    }

    const group = clientGroupsMap.get(groupKey)!
    group.totalSeconds += pData.totalSeconds
    group.projects.push({
      projectId: pid,
      projectName: pData.projectName,
      totalSeconds: pData.totalSeconds
    })
  })

  const sortedClients = Array.from(clientGroupsMap.values()).sort((a, b) => b.totalSeconds - a.totalSeconds)
  sortedClients.forEach((c) => c.projects.sort((a, b) => b.totalSeconds - a.totalSeconds))

  const totalTracked = props.summaryTotal + liveTotal

  return {
    clients: sortedClients,
    totalTracked
  }
})

// 2. Список проектов для легенды и графика
const projectItems = computed(() => {
  const list: Array<{
    key: string
    title: string
    subtitle: string
    color: string
    totalSeconds: number
    percentage: number
    chartName: string
  }> = []

  const { clients, totalTracked } = stats.value

  clients.forEach((client) => {
    client.projects.forEach((proj, idx) => {
      const opacity = client.projects.length === 1 ? 1 : Math.max(0.45, 1 - idx * 0.18)
      const projColor = hexToRgba(client.color, opacity)
      const projPercentage = totalTracked > 0 ? Math.round((proj.totalSeconds / totalTracked) * 1000) / 10 : 0

      list.push({
        key: `${client.clientId ?? 'none'}-${proj.projectId ?? 'none'}`,
        title: proj.projectName,
        subtitle: client.clientName !== proj.projectName ? client.clientName : '',
        color: projColor,
        totalSeconds: proj.totalSeconds,
        percentage: projPercentage,
        chartName: proj.projectName
      })
    })
  })

  return list.sort((a, b) => b.totalSeconds - a.totalSeconds)
})

const chartOption = computed<EChartsOption>(() => {
  const items = projectItems.value
  const totalTracked = stats.value.totalTracked

  const data = items.map((item) => ({
    value: item.totalSeconds,
    name: item.title,
    clientName: item.subtitle,
    percentage: item.percentage,
    itemStyle: { color: item.color }
  }))

  const hasData = data.length > 0 && totalTracked > 0

  return {
    title: {
      text: formatDurationClock(totalTracked),
      subtext: t('live.todayTotal'),
      left: 'center',
      top: '38%',
      textStyle: { color: CHART_TEXT_PRIMARY, fontSize: 20, fontWeight: 'bold', fontFamily: CHART_TEXT.fontFamily },
      subtextStyle: { color: CHART_TEXT.color, fontSize: 12, fontFamily: CHART_TEXT.fontFamily }
    },
    tooltip: {
      show: hasData,
      trigger: 'item',
      confine: true,
      ...CHART_TOOLTIP,
      formatter: (params: TooltipComponentFormatterCallbackParams) => {
        const p = Array.isArray(params) ? params[0] : params
        const d = p.data as ProjectPoint
        const title = d.clientName ? `${d.clientName} / ${d.name}` : d.name

        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:6px;max-width:280px;white-space:normal;line-height:1.4;">
                  <span style="margin-top:2px;">${p.marker}</span>
                  <div style="font-weight:bold;word-break:break-word;">${title}</div>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;">
                  <span style="opacity:0.7;">${t('live.pulseTooltip.tracked')}</span>
                  <b>${formatSummaryDuration(d.value)}</b>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span style="opacity:0.7;">${t('dashboard.charts.share')}:</span>
                  <b>${d.percentage}%</b>
                </div>`
      }
    },
    legend: {
      show: false
    },
    series: [
      {
        name: t('reports.charts.projects'),
        type: 'pie',
        radius: ['60%', '85%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: { ...CHART_OUTLINE_STYLE, borderRadius: 4 },
        padAngle: CHART_SEGMENT_PAD_ANGLE,
        label: { show: false },
        data: hasData
          ? data
          : [{ value: 1, name: '', itemStyle: { color: CHART_GRID } }],
        animationDurationUpdate: 0
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card border rounded-xl pa-4 d-flex flex-column h-100" elevation="0">
    <div class="d-flex align-center ga-2 mb-4">
      <v-icon icon="mdi-chart-donut" :color="CHART_ACCENTS.projects" size="22" />
      <span class="ui-type-card-title">{{ t('live.distributionTitle') }}</span>
    </div>

    <DonutChart
      :option="chartOption"
      :items="projectItems"
      :series-name="t('reports.charts.projects')"
      :empty-text="t('live.emptyPulse')"
    />
  </v-card>
</template>
