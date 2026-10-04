<script setup lang="ts">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { getPaletteColorHex, hexToRgba } from '@/common/utils/colors'
import { formatSummaryDuration } from '@/modules/tracker/utils/history'
import type { ClientShareDto, UserShareDto } from '@/modules/dashboard/types'

const props = withDefaults(
  defineProps<{
    clientShares?: ClientShareDto[]
    userShares?: UserShareDto[]
    mode?: 'clients' | 'team'
  }>(),
  {
    clientShares: () => [],
    userShares: () => [],
    mode: 'clients'
  }
)

const { t } = useI18n()
const chartRef = ref<any>(null)

const USER_COLORS = ['#06b6d4', '#aa3bff', '#3b82f6', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#f97316']

// Унифицированный список элементов для легенды справа
const legendList = computed(() => {
  if (props.mode === 'clients') {
    const list: Array<{
      key: string
      title: string
      subtitle: string
      color: string
      totalSeconds: number
      chartName: string
    }> = []

    props.clientShares.forEach((client) => {
      const baseColor = getPaletteColorHex(client.color)
      client.projects.forEach((proj, idx) => {
        const opacity = Math.max(0.4, 1 - idx * 0.15)
        const projName = proj.projectName || t('reports.summary.noProject')
        list.push({
          key: `${client.clientId || 'no-client'}-${proj.projectId || 'no-proj'}-${idx}`,
          title: projName,
          subtitle: client.clientName || 'Без клиента',
          color: hexToRgba(baseColor, opacity),
          totalSeconds: proj.totalSeconds,
          chartName: projName
        })
      })
    })

    return list.sort((a, b) => b.totalSeconds - a.totalSeconds)
  }

  // Режим 'team' (Вклад сотрудников)
  return props.userShares.map((u, index) => {
    const shortName = u.userEmail.split('@')[0]
    return {
      key: String(u.userId),
      title: shortName,
      subtitle: u.userEmail !== shortName ? u.userEmail : '',
      color: USER_COLORS[index % USER_COLORS.length],
      totalSeconds: u.totalSeconds,
      chartName: shortName
    }
  }).sort((a, b) => b.totalSeconds - a.totalSeconds)
})

// Подсветка сектора диаграммы при наведении на строчку в списке
function highlightSector(name: string) {
  if (!chartRef.value) return
  chartRef.value.dispatchAction({
    type: 'highlight',
    seriesName: props.mode === 'clients' ? 'Проекты' : 'Team',
    name
  })
}

function downplaySector(name: string) {
  if (!chartRef.value) return
  chartRef.value.dispatchAction({
    type: 'downplay',
    seriesName: props.mode === 'clients' ? 'Проекты' : 'Team',
    name
  })
}

// Конфигурация графика ECharts
const chartOption = computed(() => {
  if (props.mode === 'clients') {
    const innerClientData: any[] = []
    const outerProjectData: any[] = []

    props.clientShares.forEach((client) => {
      const baseColor = getPaletteColorHex(client.color)

      innerClientData.push({
        value: client.totalSeconds,
        name: client.clientName || 'Без клиента',
        percentage: client.percentage,
        itemStyle: { color: baseColor }
      })

      client.projects.forEach((project, index) => {
        const opacity = Math.max(0.4, 1 - index * 0.15)

        outerProjectData.push({
          value: project.totalSeconds,
          name: project.projectName || t('reports.summary.noProject'),
          clientName: client.clientName || 'Без клиента',
          percentage: project.percentage,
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
        formatter: (p: any) => {
          const title = p.seriesIndex === 0 ? p.data.name : `${p.data.clientName} / ${p.data.name}`
          return `<div style="display:flex;align-items:flex-start;gap:8px;margin-bottom:8px;max-width:280px;white-space:normal;line-height:1.4;">
                    <span style="margin-top:4px;">${p.marker}</span><span style="font-weight:bold;word-break:break-word;">${title}</span>
                  </div>
                  <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;"><span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(p.data.value)}</b></div>
                  <div style="display:flex;justify-content:space-between;gap:16px;"><span>${t('dashboard.charts.share')}</span> <b>${p.data.percentage}%</b></div>`
        }
      },
      series: [
        {
          name: 'Клиенты',
          type: 'pie',
          radius: ['0%', '42%'],
          center: ['50%', '50%'],
          itemStyle: { borderColor: '#20222c', borderWidth: 2 },
          label: { show: false },
          data: innerClientData
        },
        {
          name: 'Проекты',
          type: 'pie',
          radius: ['50%', '80%'],
          center: ['50%', '50%'],
          itemStyle: { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 },
          label: { show: false },
          data: outerProjectData
        }
      ]
    }
  }

  // Режим 'team' (Вклад сотрудников)
  const data = props.userShares.map((u, index) => ({
    value: u.totalSeconds,
    name: u.userEmail.split('@')[0],
    fullName: u.userEmail,
    itemStyle: { color: USER_COLORS[index % USER_COLORS.length] },
    percentage: u.percentage
  }))

  return {
    tooltip: {
      trigger: 'item',
      confine: true,
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255, 255, 255, 0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: any) => {
        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">${p.marker} <span style="font-weight:bold;">${p.data.fullName}</span></div>
                <div style="display:flex;justify-content:space-between;gap:16px;margin-bottom:4px;"><span>${t('dashboard.charts.time')}</span> <b>${formatSummaryDuration(p.data.value)}</b></div>
                <div style="display:flex;justify-content:space-between;gap:16px;"><span>${t('dashboard.charts.share')}</span> <b>${p.data.percentage}%</b></div>`
      }
    },
    series: [
      {
        name: 'Team',
        type: 'pie',
        radius: ['50%', '80%'],
        center: ['50%', '50%'],
        itemStyle: { borderRadius: 4, borderColor: '#20222c', borderWidth: 2 },
        label: { show: false },
        data
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4 d-flex flex-column h-100" elevation="0">
    <!-- Шапка карточки -->
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon
        :icon="mode === 'clients' ? 'mdi-briefcase-outline' : 'mdi-account-group'"
        :color="mode === 'clients' ? '#06b6d4' : '#aa3bff'"
        size="22"
      />
      <span class="text-subtitle-1 font-weight-bold text-h">
        {{ mode === 'clients' ? t('reports.charts.projectsShare') : t('reports.charts.teamWorkload') }}
      </span>
    </div>

    <!-- Общий двухколоночный layout (Бублик слева + список справа) -->
    <div class="donut-with-legend d-flex flex-column flex-sm-row align-center flex-grow-1 min-w-0">
      <div class="chart-wrapper flex-shrink-0">
        <v-chart ref="chartRef" :option="chartOption" autoresize />
      </div>

      <!-- Скроллируемый список легенды -->
      <div class="legend-list-container flex-grow-1 min-w-0 ml-sm-3 mt-3 mt-sm-0 w-100">
        <div class="legend-scroll-area d-flex flex-column ga-1">
          <div
            v-for="item in legendList"
            :key="item.key"
            class="legend-item d-flex align-center justify-space-between px-2 py-1 rounded cursor-pointer"
            :title="item.subtitle ? `${item.subtitle} / ${item.title}` : item.title"
            @mouseenter="highlightSector(item.chartName)"
            @mouseleave="downplaySector(item.chartName)"
          >
            <!-- Левая часть: точка + имя/проект и подзаголовок -->
            <div class="d-flex align-center min-w-0 mr-3 ga-2">
              <span class="legend-color-dot flex-shrink-0" :style="{ backgroundColor: item.color }"></span>
              <div class="min-w-0 text-truncate">
                <span class="text-caption font-weight-bold text-h text-truncate d-block line-height-tight">
                  {{ item.title }}
                </span>
                <span v-if="item.subtitle" class="client-subtext text-truncate d-block">
                  {{ item.subtitle }}
                </span>
              </div>
            </div>

            <!-- Правая часть: затраченное время -->
            <div class="flex-shrink-0">
              <span class="text-caption font-mono font-weight-medium text-h duration-col">
                {{ formatSummaryDuration(item.totalSeconds) }}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.min-w-0 { min-width: 0; }
.cursor-pointer { cursor: pointer; }
.font-mono { font-family: var(--mono); }

.donut-with-legend {
  height: 100%;
  min-height: 260px;
}

.chart-wrapper {
  width: 210px;
  height: 210px;
}

.legend-list-container {
  max-height: 260px;
  overflow-y: auto;
  padding-right: 6px;
}

/* Кастомный аккуратный скроллбар */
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
  color: var(--text);
  opacity: 0.65;
  line-height: 1.2;
}

.duration-col {
  text-align: right;
  white-space: nowrap;
}

@media (max-width: 600px) {
  .chart-wrapper {
    width: 100%;
    height: 190px;
  }
}
</style>