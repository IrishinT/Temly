<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useProjectColors } from '@/modules/analytics/composables/useProjectColors'
import { formatSummaryDuration, formatDurationClock } from '@/modules/tracker/utils/history'
import { useLiveTicker } from '../composables/useLiveTicker'
import type { LiveProjectShareDto, LiveMemberDto } from '../types'

const props = defineProps<{
  shares: LiveProjectShareDto[]
  summaryTotal: number
  members: LiveMemberDto[]
}>()

const { t } = useI18n()
const { getProjectColor } = useProjectColors()
const ticker = useLiveTicker()

const chartOption = computed(() => {
  let liveTotal = 0
  const liveProjectAdditions = new Map<number | null, number>()

  // 1. Считаем сколько натикало у активных ребят
  props.members.forEach(m => {
    if (m.isActive && m.currentTimer) {
      const sec = ticker.getElapsedSeconds(m.currentTimer.startTime)
      liveTotal += sec
      const pid = m.currentTimer.projectId
      liveProjectAdditions.set(pid, (liveProjectAdditions.get(pid) || 0) + sec)
    }
  })

  // 2. Складываем с сохраненными данными с бэка
  const totalTracked = props.summaryTotal + liveTotal

  const data = props.shares.map(s => {
    const liveSec = liveProjectAdditions.get(s.projectId) || 0
    const finalSec = s.totalSeconds + liveSec
    liveProjectAdditions.delete(s.projectId)
    
    return {
      value: finalSec,
      name: s.projectName || t('live.allProjects'),
      itemStyle: { color: getProjectColor(s.projectId) },
    }
  })

  // 3. Если за сегодня над проектом еще не закончили работать (нет на бэке, но таймер идет)
  liveProjectAdditions.forEach((sec, pid) => {
    if (sec > 0) {
      const m = props.members.find(m => m.isActive && m.currentTimer?.projectId === pid)
      const pName = m?.currentTimer?.projectName || t('live.allProjects')
      data.push({
        value: sec,
        name: pName,
        itemStyle: { color: getProjectColor(pid) },
      })
    }
  })

  return {
    title: {
      text: formatDurationClock(totalTracked),
      subtext: t('live.todayTotal'),
      left: 'center',
      top: '40%', // Немного подняли, чтобы влезла легенда
      textStyle: { color: '#fff', fontSize: 22, fontWeight: 'bold', fontFamily: 'monospace' },
      subtextStyle: { color: 'rgba(255,255,255,0.5)', fontSize: 12, textTransform: 'uppercase' }
    },
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(32, 34, 44, 0.95)',
      borderColor: 'rgba(255,255,255,0.1)',
      textStyle: { color: '#fff' },
      formatter: (p: any) => {
        return `<div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                  ${p.marker} <span style="font-weight:bold;">${p.name}</span>
                </div>
                <div style="display:flex;justify-content:space-between;gap:16px;">
                  <span style="opacity:0.7;">${t('live.pulseTooltip.tracked')}</span> <b>${formatSummaryDuration(p.data.value)}</b>
                </div>`
      }
    },
    legend: {
      show: true,
      type: 'scroll',
      orient: 'horizontal',
      bottom: '0%',
      left: 'center',
      textStyle: { color: 'rgba(255,255,255,0.7)', fontSize: 12 },
      pageTextStyle: { color: '#fff' },
      pageIconColor: '#aa3bff',
      itemWidth: 10,
      itemHeight: 10
    },
    series: [
      {
        type: 'pie',
        radius: ['55%', '75%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 4,
          borderColor: '#20222c',
          borderWidth: 3
        },
        label: { show: false },
        data,
        animationDurationUpdate: 0 // Отключаем дерганую анимацию, чтобы кольцо крутилось плавно
      }
    ]
  }
})
</script>

<template>
  <v-card class="chart-card bg-surface border rounded-xl pa-4 d-flex flex-column h-100" elevation="0">
    <div class="d-flex align-center ga-2 mb-2">
      <v-icon icon="mdi-chart-donut" color="#aa3bff" size="22" />
      <span class="text-subtitle-1 font-weight-bold text-h">{{ t('live.distributionTitle') }}</span>
    </div>
    
    <div class="chart-container flex-grow-1">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.chart-container { min-height: 260px; width: 100%; }
</style>