<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useQuery } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { hexToRgba, NO_ENTITY_COLOR } from '@/common/utils/colors'
import { useEntityColor } from '@/common/composables/useEntityColor'
import { UI_KIT_CHART_ACCENTS, UI_KIT_CHART_OUTLINE_STYLE, UI_KIT_CHART_SEGMENT_PAD_ANGLE, UI_KIT_CHART_TEXT, UI_KIT_CHART_TEXT_PRIMARY } from '@/modules/ui-kit/uiKitChartTokens'
import { formatSummaryDuration, formatDurationClock } from '@/modules/tracker/utils/history'
import { useLiveTicker } from '../composables/useLiveTicker'
import type { LiveProjectShareDto, LiveMemberDto } from '../types'
import type { ProjectResponse } from '@/modules/projects/types'
import type VChart from 'vue-echarts'
import type { DefaultLabelFormatterCallbackParams } from 'echarts'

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
  uiKitDemo?: boolean
}>()

const { t } = useI18n()
const ticker = useLiveTicker()
const workspaceStore = useWorkspaceStore()
const getEntityColor = useEntityColor()
const chartRef = ref<InstanceType<typeof VChart> | null>(null)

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
      : (projectEntity?.clientName || 'Без клиента')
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

function highlightSector(name: string) {
  if (!chartRef.value) return
  chartRef.value.dispatchAction({
    type: 'highlight',
    seriesName: 'Проекты',
    name
  })
}

function downplaySector(name: string) {
  if (!chartRef.value) return
  chartRef.value.dispatchAction({
    type: 'downplay',
    seriesName: 'Проекты',
    name
  })
}

// 3. Опции ECharts
const chartOption = computed(() => {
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
      textStyle: { color: props.uiKitDemo ? UI_KIT_CHART_TEXT_PRIMARY : '#fff', fontSize: 20, fontWeight: 'bold', fontFamily: props.uiKitDemo ? UI_KIT_CHART_TEXT.fontFamily : 'monospace' },
      subtextStyle: { color: props.uiKitDemo ? UI_KIT_CHART_TEXT.color : 'rgba(255,255,255,0.5)', fontSize: 12, fontFamily: props.uiKitDemo ? UI_KIT_CHART_TEXT.fontFamily : undefined, textTransform: 'uppercase' }
    },
    tooltip: {
      show: hasData,
      trigger: 'item',
      confine: true,
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: DefaultLabelFormatterCallbackParams) => {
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
                  <span style="opacity:0.7;">Доля:</span> 
                  <b>${d.percentage}%</b>
                </div>`
      }
    },
    legend: {
      show: false
    },
    series: [
      {
        name: 'Проекты',
        type: 'pie',
        radius: ['60%', '85%'],
        center: ['50%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: props.uiKitDemo ? { ...UI_KIT_CHART_OUTLINE_STYLE, borderRadius: 4 } : { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 },
        padAngle: props.uiKitDemo ? UI_KIT_CHART_SEGMENT_PAD_ANGLE : 0,
        label: { show: false },
        data: hasData
          ? data
          : [{ value: 1, name: '', itemStyle: { color: 'rgba(255, 255, 255, 0.05)' } }],
        animationDurationUpdate: 0
      }
    ]
  }
})
</script>

<template>
  <v-card :class="['chart-card bg-surface border rounded-xl pa-4 d-flex flex-column h-100', uiKitDemo && 'ui-kit-chart-card']" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-chart-donut" :color="uiKitDemo ? UI_KIT_CHART_ACCENTS.projects : '#aa3bff'" size="22" />
      <span class="text-subtitle-1 font-weight-bold text-h" :class="uiKitDemo && 'ui-type-card-title'">{{ t('live.distributionTitle') }}</span>
    </div>

    <div class="donut-with-legend d-flex flex-column flex-sm-row align-center flex-grow-1 min-w-0">
      <!-- Увеличенный бублик -->
      <div class="chart-wrapper flex-shrink-0">
        <v-chart ref="chartRef" :option="chartOption" autoresize />
      </div>

      <!-- Легенда строго максимум в 2 колонки -->
      <div class="legend-list-container flex-grow-1 min-w-0 ml-sm-5 mt-3 mt-sm-0 w-100">
        <div
          v-if="projectItems.length === 0"
          class="d-flex align-center justify-center h-100 text-caption text-medium-emphasis opacity-60 py-4 text-center"
        >
          {{ t('live.emptyPulse') }}
        </div>

        <div v-else class="legend-scroll-area">
          <div
            v-for="item in projectItems"
            :key="item.key"
            class="legend-item d-flex align-center px-3 py-1 rounded-lg cursor-pointer min-w-0"
            :title="item.subtitle ? `${item.subtitle} / ${item.title}` : item.title"
            @mouseenter="highlightSector(item.chartName)"
            @mouseleave="downplaySector(item.chartName)"
          >
            <!-- Маркер цвета клиента -->
            <span class="legend-color-dot flex-shrink-0 mr-2" :style="{ backgroundColor: item.color }"></span>

            <!-- Название проекта и клиент без искусственного ограничения ширины -->
            <div class="min-w-0 item-text-container flex-shrink-1">
              <span class="text-caption font-weight-bold text-h text-truncate d-block line-height-tight">
                {{ item.title }}
              </span>
              <span v-if="item.subtitle" class="client-subtext text-truncate d-block">
                {{ item.subtitle }}
              </span>
            </div>

            <!-- Пунктирная линия-заполнитель -->
            <div class="leader-line flex-grow-1 mx-2"></div>

            <!-- Числовое значение и процент -->
            <div class="d-flex align-center ga-2 flex-shrink-0">
              <span class="text-caption font-mono font-weight-medium text-h duration-col">
                {{ formatSummaryDuration(item.totalSeconds) }}
              </span>
              <span class="percentage-badge">
                {{ Math.round(item.percentage) }}%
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

.donut-with-legend {
  height: 100%;
  min-height: 260px;
}
.chart-wrapper {
  width: 260px;
  height: 260px;
}
.legend-list-container {
  max-height: 260px;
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

/* Строго максимум 2 колонки на десктопе */
.legend-scroll-area {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 24px;
}

@media (max-width: 860px) {
  .legend-scroll-area {
    grid-template-columns: 1fr;
    gap: 6px;
  }
}

.legend-item {
  transition: background 0.15s ease;
  min-height: 38px;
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

/* Направляющая линия */
.leader-line {
  height: 1px;
  border-bottom: 1px dashed rgba(255, 255, 255, 0.12);
  min-width: 10px;
  align-self: center;
}
.legend-item:hover .leader-line {
  border-bottom-color: rgba(255, 255, 255, 0.25);
}

/* Бейдж процента */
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
    height: 220px;
  }
}
</style>
