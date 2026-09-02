<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useProjectColors } from '@/modules/dashboard/composables/useProjectColors'
import { formatSummaryDuration, formatDurationClock } from '@/modules/tracker/utils/history'
import type { LiveProjectShareDto } from '../types'

const props = defineProps<{
  shares: LiveProjectShareDto[]
  totalTrackedTodaySeconds: number
}>()

const { t } = useI18n()
const { getProjectColor } = useProjectColors()

const chartOption = computed(() => {
  const data = props.shares.map(s => ({
    value: s.totalSeconds,
    name: s.projectName || t('live.allProjects'),
    itemStyle: { color: getProjectColor(s.projectId) },
    percentage: s.percentage
  }))

  return {
    title: {
      text: formatDurationClock(props.totalTrackedTodaySeconds),
      subtext: t('live.todayTotal'),
      left: 'center',
      top: 'center',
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
        data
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
    
    <div v-if="shares.length === 0" class="empty-placeholder d-flex align-center justify-center">
      <span class="text-medium-emphasis">{{ t('live.emptyPulse') }}</span>
    </div>
    <div v-else class="chart-container flex-grow-1">
      <v-chart :option="chartOption" autoresize />
    </div>
  </v-card>
</template>

<style scoped>
.bg-surface { background: var(--code-bg) !important; }
.text-h { color: var(--text-h); }
.chart-container, .empty-placeholder { min-height: 260px; width: 100%; }
</style>